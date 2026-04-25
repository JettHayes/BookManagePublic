// Backend source file for UserService.
package org.example.bookmanage.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.Resource;
import org.example.bookmanage.DTO.UserRegisterDTO;
import org.example.bookmanage.VO.UserVO;
import org.example.bookmanage.constant.RoleConstant;
import org.example.bookmanage.constant.UserStatusConstant;

import org.example.bookmanage.entity.*;
import org.example.bookmanage.DTO.UserPasswordUpdateDTO;
import org.example.bookmanage.exception.ServiceException;
import org.example.bookmanage.mapper.*;
import org.example.bookmanage.util.JwtTokenUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {
    @Resource
    private UserMapper userMapper;

    @Value("${user.defaultPassword}")
    private String DEFAULT_PWD;

    @Resource
    private PasswordEncoder bCryptPasswordEncoder;

    @Resource
    private BorrowRecordMapper borrowRecordMapper;
    @Resource
    private CommentMapper commentMapper;
    @Resource
    private RatingMapper ratingMapper;
    @Autowired
    private CollectionMapper collectionMapper;

    

    public User getByEmail(String email) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (user == null) {
            throw new ServiceException("邮箱不存在");
        }
        return user;
    }

    

    public UserVO login(User user) {
        User dbUser = getByUsername(user.getUsername());
        if (dbUser.getStatus().equals(UserStatusConstant.DISABLED)) {
            throw new ServiceException("账号已被禁用，请联系管理员");
        }

        if (!bCryptPasswordEncoder.matches(user.getPassword(), dbUser.getPassword())) {
            throw new ServiceException("用户名或密码错误");
        }

        String token = JwtTokenUtils.genToken(String.valueOf(dbUser.getId()), dbUser.getPassword());

        UserVO vo = toVO(dbUser);
        vo.setToken(token);
        return vo;
    }

    

    @Transactional(rollbackFor = Exception.class)
    public Long register(UserRegisterDTO registerDTO) {
        if (!registerDTO.getPassword().equals(registerDTO.getConfirmPassword())) {
            throw new ServiceException("两次输入的密码不一致");
        }

        if (userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, registerDTO.getUsername())) != null) {
            throw new ServiceException("用户名已存在");
        }

        if (userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getEmail, registerDTO.getEmail())) != null) {
            throw new ServiceException("邮箱已被使用");
        }

        User user = new User();
        BeanUtils.copyProperties(registerDTO, user);

        user.setPassword(bCryptPasswordEncoder.encode(registerDTO.getPassword()));
        user.setRoleType(RoleConstant.USER);
        user.setStatus(UserStatusConstant.NORMAL);

        if (userMapper.insert(user) <= 0) {
            throw new ServiceException("注册失败");
        }

        return user.getId();
    }

    

    public List<UserVO> getUserByRole(String roleCode) {
        List<User> users = userMapper.selectList(
            new LambdaQueryWrapper<User>()
                .eq(User::getRoleType, roleCode)
        );
        if (users.isEmpty()) {
            throw new ServiceException("未找到该角色的用户");
        }
        return users.stream().map(this::toVO).toList();
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void createUser(User user) {
        if (userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, user.getUsername())
            ) != null) {
            throw new ServiceException("用户名已存在");
        }

        if (userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                    .eq(User::getEmail, user.getEmail())
            ) != null) {
            throw new ServiceException("邮箱已被使用");
        }

        user.setPassword(StringUtils.isNotBlank(user.getPassword()) ? user.getPassword() : DEFAULT_PWD);
        user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));

        if (user.getStatus() == null) {
            user.setStatus(UserStatusConstant.NORMAL);
        }

        if (userMapper.insert(user) <= 0) {
            throw new ServiceException("用户创建失败");
        }
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void updateUser(Long id, User user) {
        if (userMapper.selectById(id) == null) {
            throw new ServiceException("要更新的用户不存在");
        }

        if (user.getUsername() != null) {
            User existUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                    .eq(User::getUsername, user.getUsername())
            );
            if (existUser != null && !existUser.getId().equals(id)) {
                throw new ServiceException("新用户名已被使用");
            }
        }

        if (user.getEmail() != null) {
            User existUser = userMapper.selectOne(
                new LambdaQueryWrapper<User>()
                    .eq(User::getEmail, user.getEmail())
            );
            if (existUser != null && !existUser.getId().equals(id)) {
                throw new ServiceException("新邮箱已被使用");
            }
        }

        user.setId(id);
        user.setPassword(null);

        if (userMapper.updateById(user) <= 0) {
            throw new ServiceException("用户更新失败");
        }
    }

    

    public User getByUsername(String username) {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username)
        );
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        return user;
    }

    

    public UserVO getUserVOByUsername(String username) {
        return toVO(getByUsername(username));
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void deleteBatch(List<Integer> ids) {
        for (Integer id : ids) {
            User user = userMapper.selectById(id);
            if (user != null) {
                deleteRelated(user);
            }
        }
        if (userMapper.deleteBatchIds(ids) <= 0) {
            throw new ServiceException("批量删除失败");
        }
    }

    

    public List<UserVO> getUserList() {
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<>());
        if (users.isEmpty()) {
            throw new ServiceException("未找到任何用户");
        }
        return users.stream().map(this::toVO).toList();
    }

    

    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }
        return user;
    }

    

    public UserVO getUserVOById(Long id) {
        return toVO(getUserById(id));
    }

    

    public Page<UserVO> getUsersByPage(String username, String sex, String name, String roleType, Integer status, Integer currentPage, Integer size) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.isNotBlank(username)) {
            queryWrapper.like(User::getUsername, username);
        }

        if (StringUtils.isNotBlank(name)) {
            queryWrapper.like(User::getName, name);
        }
        if (StringUtils.isNotBlank(roleType)) {
            queryWrapper.eq(User::getRoleType, roleType);
        }

        if (status != null) {
            queryWrapper.eq(User::getStatus, status);
        }

        Page<User> entityPage = userMapper.selectPage(new Page<>(currentPage, size), queryWrapper);
        Page<UserVO> voPage = new Page<>(entityPage.getCurrent(), entityPage.getSize(), entityPage.getTotal());
        voPage.setRecords(entityPage.getRecords().stream().map(this::toVO).toList());
        return voPage;
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(Long id, UserPasswordUpdateDTO update) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }

        if (!bCryptPasswordEncoder.matches(update.getOldPassword(), user.getPassword())) {
            throw new ServiceException("原密码错误");
        }
        if (bCryptPasswordEncoder.matches(update.getNewPassword(), user.getPassword())) {
            throw new ServiceException("新密码不能与原密码相同");
        }

        user.setPassword(bCryptPasswordEncoder.encode(update.getNewPassword()));
        if (userMapper.updateById(user) <= 0) {
            throw new ServiceException("密码修改失败");
        }
    }

    

    public boolean existsByEmail(String email) {
        Long count = userMapper.selectCount(
            new LambdaQueryWrapper<User>().eq(User::getEmail, email)
        );
        return count != null && count > 0;
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void resetPasswordByEmail(String email, String newPassword) {
        User user = userMapper.selectOne(
            new LambdaQueryWrapper<User>().eq(User::getEmail, email)
        );
        if (user == null) {
            throw new ServiceException("邮箱不存在");
        }
        if (bCryptPasswordEncoder.matches(newPassword, user.getPassword())) {
            throw new ServiceException("新密码不能与原密码相同");
        }
        user.setPassword(bCryptPasswordEncoder.encode(newPassword));
        if (userMapper.updateById(user) <= 0) {
            throw new ServiceException("密码重置失败");
        }
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void deleteUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user != null) {
            deleteRelated(user);
        }
        if (userMapper.deleteById(id) <= 0) {
            throw new ServiceException("删除失败");
        }
    }

    

    @Transactional(rollbackFor = Exception.class)
    public void resetPasswordById(Long userId, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }

        user.setPassword(bCryptPasswordEncoder.encode(newPassword));
        if (userMapper.updateById(user) <= 0) {
            throw new ServiceException("密码重置失败");
        }
    }

    

    public UserVO toVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO vo = new UserVO();
        BeanUtils.copyProperties(user, vo);
        return vo;
    }

    private void deleteRelated(User user) {
        ratingMapper.delete(new LambdaQueryWrapper<Rating>().eq(Rating::getUserId, user.getId()));
        commentMapper.delete(new LambdaQueryWrapper<Comment>().eq(Comment::getUserId, user.getId()));
        commentMapper.delete(new LambdaQueryWrapper<Comment>().eq(Comment::getUserId, user.getId()));
        collectionMapper.delete(new LambdaQueryWrapper<Collection>().eq(Collection::getUserId, user.getId()));
        borrowRecordMapper.delete(new LambdaQueryWrapper<BorrowRecord>().eq(BorrowRecord::getUserId, user.getId()));
    }
}
