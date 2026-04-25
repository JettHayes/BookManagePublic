<!-- Frontend component for Profile. -->
<template>
  <div class="profile-container">
    <div class="page-header">
      <div>
        <h1 class="page-title">个人信息</h1>
        <p class="page-subtitle">统一管理账号资料、密码与借阅历史。</p>
      </div>
    </div>

    <el-card class="profile-card">
      <el-tabs v-model="activeTab">
        
        <el-tab-pane label="基本信息" name="info">
          <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-width="100px"
            class="profile-form">
            <el-form-item label="用户名">
              <el-input v-model="profileForm.username" disabled />
            </el-form-item>

            <el-form-item label="昵称" prop="name">
              <el-input v-model="profileForm.name" placeholder="请输入昵称" />
            </el-form-item>

            <el-form-item label="邮箱" prop="email">
              <el-input v-model="profileForm.email" placeholder="请输入邮箱" />
            </el-form-item>

            <el-form-item label="手机号码" prop="phone">
              <el-input v-model="profileForm.phone" placeholder="请输入手机号码" />
            </el-form-item>

            <el-form-item label="头像">
              <div class="avatar-upload-container">
                <div class="avatar-preview">
                  <img :src="profileForm.avatar ? ('/api' + profileForm.avatar) : defaultAvatar" alt="头像预览"
                    class="avatar-image" />
                  <div v-if="avatarUploading" class="avatar-uploading">
                    <div class="loading-spinner"></div>
                  </div>
                </div>
                <div class="avatar-upload">
                  <el-upload class="avatar-uploader" :auto-upload="true" :show-file-list="false"
                    :on-success="handleAvatarSuccess" :before-upload="beforeAvatarUpload" :on-error="handleAvatarError"
                    :http-request="customUpload" :disabled="avatarUploading">
                    <el-button type="primary" :disabled="avatarUploading">
                      {{ avatarUploading ? '上传中...' : '选择头像' }}
                    </el-button>
                  </el-upload>
                  <div class="upload-tip">
                    <small>支持 jpg、png、gif 格式，文件大小不超过 2MB</small>
                  </div>
                </div>
              </div>
            </el-form-item>

            <el-form-item class="form-actions">
              <el-button type="primary" :loading="loading" @click="handleUpdateProfile">
                保存修改
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        
        <el-tab-pane label="修改密码" name="password">
          <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-width="120px"
            class="password-form">
            <el-form-item label="当前密码" prop="oldPassword">
              <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入当前密码" show-password />
            </el-form-item>

            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" show-password />
            </el-form-item>

            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password />
            </el-form-item>

            <el-form-item class="form-actions">
              <el-button type="primary" :loading="passwordLoading" @click="handleUpdatePassword">
                修改密码
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        
        <el-tab-pane label="借阅历史" name="history">
          <div class="borrow-history" v-if="borrowHistory.length > 0">
            <el-table :data="borrowHistory" style="width: 100%">
              <el-table-column prop="bookName" label="图书名称" />
              <el-table-column prop="borrowTime" label="借阅日期" />
              <el-table-column prop="returnTime" label="归还日期" />
              <el-table-column prop="status" label="状态">
                <template #default="scope">
                  <el-tag :type="scope.row.status === '已归还' ? 'success' : 'warning'">
                    {{ scope.row.status }}
                  </el-tag>
                </template>
              </el-table-column>
            </el-table>

            <div class="pagination">
              <el-pagination :current-page="currentPage" :page-size="pageSize" :total="total"
                layout="total, prev, pager, next" @current-change="handlePageChange" />
            </div>
          </div>
          <el-empty description="暂无借阅记录" v-else />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { useUserStore } from '@/store/user';
import request from '@/utils/request';

const userStore = useUserStore();
const activeTab = ref('info');
const loading = ref(false);
const passwordLoading = ref(false);
const profileFormRef = ref(null);
const passwordFormRef = ref(null);
const defaultAvatar = '/vite.svg';

const borrowHistory = ref([]);
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);

const profileForm = reactive({
  id: '',
  username: '',
  name: '',
  email: '',
  phone: '',
  avatar: '',
  roleType: '',
  status: null
});

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
});

const avatarUploading = ref(false);

const validateConfirmPassword = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入新密码'));
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入密码不一致!'));
  } else {
    callback();
  }
};

const emailPattern = /^[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)*@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/;

const phonePattern = /^1[3-9]\d{9}$/;

const profileRules = {
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度应在2到20个字符之间', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { pattern: emailPattern, message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  phone: [
    { pattern: phonePattern, message: '请输入有效的手机号码', trigger: 'blur' }
  ]
};

const validateNewPassword = (rule, value, callback) => {
  if (value === passwordForm.oldPassword && value !== '') {
    callback(new Error('新密码不能与原密码相同!'));
  } else {
    callback();
  }
};

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' },
    { min: 6, max: 100, message: '密码长度应在6到100个字符之间', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 100, message: '密码长度应在6到100个字符之间', trigger: 'blur' },
    { validator: validateNewPassword, trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
};

const loadUserInfo = async () => {
  try {
    
    const res = await request.get('/user/current');
    
    if (res) {
      profileForm.id = res.id;
      profileForm.username = res.username || '';
      profileForm.name = res.name || '';
      profileForm.email = res.email || '';
      profileForm.phone = res.phone || '';
      profileForm.avatar = res.avatar || '';
      profileForm.roleType = res.roleType || '';
      profileForm.status = res.status;

      
      userStore.setUserInfo(res);
    } else {
      ElMessage.error('获取用户信息失败');
    }
  } catch (error) {
    console.error('获取用户信息失败:', error);
    ElMessage.error('获取用户信息失败');
  }
};

const loadBorrowHistory = async () => {
  try {
    
    await request.get('/borrow/user/records', {
      userId: userStore.userInfo.id,
      currentPage: currentPage.value,
      size: pageSize.value
    }, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        if (res && res.records) {
          borrowHistory.value = res.records.map(record => ({
            bookName: record.bookTitle || '未知书名',
            borrowTime: formatDate(record.borrowTime) || '',
            returnTime: formatDate(record.actualReturnTime) || '',
            status: getBorrowStatusText(record.status)
          }));
          total.value = res.total || 0;
        } else {
          borrowHistory.value = [];
          total.value = 0;
        }
      }
    });
  } catch (error) {
    console.error('获取借阅历史失败:', error);
    ElMessage.error('获取借阅历史失败');
    borrowHistory.value = [];
    total.value = 0;
  }
};

const formatDate = (dateString) => {
  if (!dateString) return '';

  try {
    const date = new Date(dateString);
    if (isNaN(date.getTime())) return dateString; 

    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    const hours = String(date.getHours()).padStart(2, '0');
    const minutes = String(date.getMinutes()).padStart(2, '0');

    return `${year}-${month}-${day} ${hours}:${minutes}`;
  } catch (error) {
    console.error('日期格式化失败:', error);
    return dateString; 
  }
};

const getBorrowStatusText = (status) => {
  switch (status) {
    
    case 0: return '已取消';
    case 1: return '待审核';
    case 2: return '借阅中';
    case 3: return '已归还';
    case 4: return '已逾期';
    case 5: return '审核拒绝';
    default: return '未知状态';
  }
};

const beforeAvatarUpload = (file) => {
  const isImage = file.type.startsWith('image/');
  const isLt2M = file.size / 1024 / 1024 < 2;

  if (!isImage) {
    ElMessage.error('头像必须是图片文件!');
    return false;
  }
  if (!isLt2M) {
    ElMessage.error('图片大小不能超过 2MB!');
    return false;
  }

  
  avatarUploading.value = true;
  return true;
};

const customUpload = async (options) => {
  try {
    const { file, onSuccess, onError } = options;

    
    const formData = new FormData();
    formData.append('file', file);

    
    request.post('/file/upload/img', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      showDefaultMsg: false,
      onSuccess: (res) => {
        
        console.log('上传成功，响应数据:', res);

        
        
        onSuccess({
          code: 200,
          data: res,
          msg: '上传成功'
        });
      },
      onError: (error) => {
        
        console.error('upload onError回调:', error);
        avatarUploading.value = false;
        onError(error);
      }
    }).catch(error => {
      console.error('文件上传请求失败:', error);
      avatarUploading.value = false;
      options.onError(error);
    });
  } catch (error) {
    console.error('文件上传方法捕获错误:', error);
    avatarUploading.value = false;
    options.onError(error);
  }
};

const handleAvatarSuccess = (response) => {
  avatarUploading.value = false;

  
  console.log('handleAvatarSuccess接收到的响应:', response);

  
  if (response) {
    
    profileForm.avatar = response.data;

    
    handleUpdateAvatar();
  } else {
    
  }
};

const handleAvatarError = (error) => {
  avatarUploading.value = false;
  console.error('handleAvatarError回调:', error);
  ElMessage.error('头像上传失败，请稍后重试');
};

const handleUpdateAvatar = async () => {
  if (!profileForm.id || !profileForm.avatar) {
    console.warn('缺少用户ID或头像路径，无法更新头像');
    return;
  }

  try {
    
    const updateData = {
      avatar: profileForm.avatar
    };

    console.log('开始更新头像数据:', updateData);

    
    await request.put(`/user/profile/${profileForm.id}`, updateData, {
      
      showDefaultMsg: false,
      onSuccess: (res) => {
        console.log('头像更新成功，响应:', res);
        
        userStore.setUserInfo({
          ...userStore.userInfo,
          avatar: res
        });

        
        ElMessage.success("头像更新成功");
      },
      onError: (error) => {
        
        console.error('更新头像失败(onError):', error);
        ElMessage.error(error.message || '更新头像失败');
      }
    });
  } catch (error) {
    console.error('更新头像失败(catch):', error);
    ElMessage.error(error.message || '更新头像失败');
  }
};

const handleUpdateProfile = async () => {
  if (loading.value) return;

  await profileFormRef.value.validate(async (valid) => {
    if (!valid) return;

    try {
      loading.value = true;

      if (!profileForm.id) {
        ElMessage.error('无法获取用户ID，请重新登录');
        return;
      }

      
      const updateData = {
        name: profileForm.name,
        phone: profileForm.phone,
        email: profileForm.email,
        avatar: profileForm.avatar || ''
      };

      
      await request.put(`/user/profile/${profileForm.id}`, updateData, {
        successMsg: "个人信息更新成功",
        onSuccess: () => {
          loadUserInfo(); 
        }
      });
    } catch (error) {
      console.error('更新用户信息失败:', error);
      ElMessage.error(error.message || '更新用户信息失败');
    } finally {
      loading.value = false;
    }
  });
};

const handleUpdatePassword = async () => {
  if (passwordLoading.value) return;

  await passwordFormRef.value.validate(async (valid) => {
    if (!valid) return;

    try {
      passwordLoading.value = true;

      if (!profileForm.id) {
        ElMessage.error('无法获取用户ID，请重新登录');
        return;
      }

      
      const passwordData = {
        oldPassword: passwordForm.oldPassword,
        newPassword: passwordForm.newPassword
      };

      
      await request.put(`/user/password/${profileForm.id}`, passwordData, {
        successMsg: "密码修改成功！",
        onSuccess: () => {
          
          passwordFormRef.value.resetFields();
        }
      });
    } catch (error) {
      console.error('修改密码失败:', error);
      ElMessage.error(error.message || '修改密码失败');
    } finally {
      passwordLoading.value = false;
    }
  });
};

const handlePageChange = (page) => {
  currentPage.value = page;
  loadBorrowHistory();
};

onMounted(() => {
  loadUserInfo();
  loadBorrowHistory();
});
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.profile-container {
  padding: $space-lg;
  max-width: 960px;
  margin: 0 auto;
  min-height: calc(100vh - 64px);
  background-color: $color-bg-page;

  :deep(.el-breadcrumb) {
    color: $color-text-secondary;
  }

  :deep(.el-tabs__item.is-active) {
    color: $color-primary;
    font-weight: 600;
  }

  :deep(.el-tabs__active-bar) {
    background: linear-gradient(90deg, $color-primary, $color-primary-dark);
  }
}

.page-header {
  margin-bottom: $space-lg;
  padding: 18px $space-lg;
  @include section-title-bar;
  animation: fadeInUpSoft 420ms cubic-bezier(0.22, 1, 0.36, 1) both;
}

.page-title {
  margin: 0 0 $space-xs;
  font-size: 24px;
  font-weight: 700;
  line-height: 1.3;
  color: $color-text-primary;
}

.page-subtitle {
  margin: 0;
  font-size: $text-sm;
  color: $color-text-secondary;
}

.profile-card {
  width: 100%;
  max-width: 800px;
  margin: 0 auto;
  @include card($radius-lg, false);
  animation: fadeInUpSoft 520ms cubic-bezier(0.22, 1, 0.36, 1) 90ms both;
}

.profile-form,
.password-form {
  max-width: 600px;
  margin: 0 auto;
  padding: $space-lg 0;
}

.form-actions {
  margin-top: calc(#{$space-xl} + #{$space-lg});

  :deep(.el-form-item__content) {
    justify-content: center;
    margin-left: 0 !important;
  }

  :deep(.el-button) {
    min-width: 140px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .page-header,
  .profile-card {
    animation: none !important;
  }
}

.pagination {
  margin-top: $space-lg;
  text-align: right;
}

.borrow-history {
  margin-top: $space-lg;

  :deep(.el-table th.el-table__cell) {
    background-color: $color-bg-page;
    color: $color-text-secondary;
    font-weight: 600;
  }
}

.avatar-upload-container {
  display: flex;
  align-items: center;
}

.avatar-preview {
  width: 100px;
  height: 100px;
  border-radius: 50%;
  overflow: hidden;
  margin-right: $space-lg;
  border: 2px solid $color-border;
  box-shadow: $shadow-md;
  transition: all $duration-normal;
  position: relative;

  &:hover {
    transform: scale(1.05);
    box-shadow: $shadow-lg;
  }
}

.avatar-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.avatar-upload {
  display: flex;
  flex-direction: column;
}

.avatar-uploader {
  margin-bottom: $space-sm;
}

.upload-tip {
  font-size: $text-xs;
  color: $color-text-tertiary;
  margin-top: $space-xs;
}

.avatar-uploading {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba($color-sidebar-bg, 0.58);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.loading-spinner {
  width: 30px;
  height: 30px;
  border: 3px solid $color-bg-page;
  border-top: 3px solid $color-primary;
  border-radius: 50%;
  animation: spin 1s linear infinite;
  margin-bottom: $space-sm;
}

.upload-progress {
  color: $color-text-inverse;
  font-size: $text-md;
  font-weight: bold;
  margin-bottom: $space-sm;
}

.cancel-upload {
  margin-top: $space-sm;
}

@keyframes spin {
  0% {
    transform: rotate(0deg);
  }

  100% {
    transform: rotate(360deg);
  }
}

@media (max-width: 600px) {
  .avatar-upload-container {
    flex-direction: column;
    align-items: center;
  }

  .avatar-preview {
    margin-right: 0;
    margin-bottom: $space-md;
  }

  .avatar-upload {
    align-items: center;
  }
}
</style>
