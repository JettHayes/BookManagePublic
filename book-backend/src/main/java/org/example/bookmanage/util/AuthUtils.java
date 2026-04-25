// Backend source file for AuthUtils.
package org.example.bookmanage.util;

import org.example.bookmanage.constant.RoleConstant;
import org.example.bookmanage.entity.User;
import org.example.bookmanage.exception.ServiceException;

public final class AuthUtils {

    private AuthUtils() {
    }

    public static User requireCurrentUser() {
        User u = JwtTokenUtils.getCurrentUser();
        if (u == null) {
            throw new ServiceException("未登录或登录已失效");
        }
        return u;
    }

    public static void requireAdmin(User user) {
        if (user == null || !RoleConstant.ADMIN.equals(user.getRoleType())) {
            throw new ServiceException("无权限执行此操作");
        }
    }

    public static void requireAdminOrLibrarian(User user) {
        if (user == null) {
            throw new ServiceException("未登录或登录已失效");
        }
        String role = user.getRoleType();
        if (RoleConstant.ADMIN.equals(role) || RoleConstant.LIBRARIAN.equals(role)) {
            return;
        }
        throw new ServiceException("无权限执行此操作");
    }

    
    public static void requireSelfOrAdmin(User current, Long targetUserId) {
        if (targetUserId == null) {
            throw new ServiceException("用户ID无效");
        }
        if (targetUserId.equals(current.getId())) {
            return;
        }
        requireAdmin(current);
    }

    

    public static Long resolveActingUserId(Long requestedUserId) {
        User current = requireCurrentUser();
        if (requestedUserId == null) {
            return current.getId();
        }
        if (requestedUserId.equals(current.getId())) {
            return current.getId();
        }
        requireAdminOrLibrarian(current);
        return requestedUserId;
    }

    
    public static Long resolveRecommendationUserId(Long requestedUserId) {
        User current = requireCurrentUser();
        if (requestedUserId == null) {
            return current.getId();
        }
        if (requestedUserId.equals(current.getId())) {
            return requestedUserId;
        }
        requireAdmin(current);
        return requestedUserId;
    }

    
    public static Long resolveOptionalRecommendationUserId(Long requestedUserId) {
        if (requestedUserId == null) {
            return null;
        }
        User current = requireCurrentUser();
        if (requestedUserId.equals(current.getId())) {
            return requestedUserId;
        }
        requireAdmin(current);
        return requestedUserId;
    }
}
