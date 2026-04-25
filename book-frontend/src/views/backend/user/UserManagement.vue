<!-- Frontend component for UserManagement. -->
<template>
  <div class="user-management-container">
    <div class="page-header">
      <div class="header-content">
        <h2 class="page-title">用户管理</h2>
        <p class="page-subtitle">管理系统中的用户账户</p>
      </div>
      <span class="result-chip">共 {{ total }} 个用户</span>
    </div>

    <div class="search-wrapper">
      <el-form :inline="true" :model="queryParams" class="search-form" @submit.prevent="handleSearch">
        <el-form-item label="用户名">
          <el-input v-model="queryParams.username" placeholder="请输入用户名" clearable @keyup.enter="handleSearch" />
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="queryParams.roleType" placeholder="请选择角色" clearable>
            <el-option label="管理员" value="ADMIN" />
            <el-option label="图书管理员" value="LIBRARIAN" />
            <el-option label="普通用户" value="USER" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon>
              <Search />
            </el-icon>查询
          </el-button>
          <el-button @click="resetQuery">
            <el-icon>
              <Refresh />
            </el-icon>重置
          </el-button>
        </el-form-item>
        <el-form-item class="batch-actions">
          <el-button type="primary" @click="handleAddUser">
            <el-icon>
              <Plus />
            </el-icon>新增用户
          </el-button>
          <el-button class="batch-delete-btn" type="danger" :disabled="!selectedRows.length" @click="handleBatchDelete">
            <el-icon>
              <Delete />
            </el-icon>批量删除
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="table-container">
      <el-table v-loading="loading" :data="userList" style="width: 100%" border
        @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="头像" width="90" align="center">
          <template #default="scope">
            <el-avatar :size="40" :src="scope.row.avatar ? ('/api' + scope.row.avatar) : ''" class="user-avatar">
              {{ getAvatarText(scope.row) }}
            </el-avatar>
          </template>
        </el-table-column>
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="name" label="昵称" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column prop="roleType" label="角色">
          <template #default="scope">
            <el-tag :type="scope.row.roleType === 'ADMIN' ? 'danger' :
              scope.row.roleType === 'LIBRARIAN' ? 'warning' : 'success'">
              {{ scope.row.roleType === 'ADMIN' ? '管理员' :
                scope.row.roleType === 'LIBRARIAN' ? '图书管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态">
          <template #default="scope">
            <el-switch v-model="scope.row.status" :active-value="1" :inactive-value="0"
              @change="handleStatusChange(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间">
          <template #default="scope">
            {{ formatDateTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220">
          <template #default="scope">
            <el-button type="primary" link @click="handleEdit(scope.row)">
              编辑
            </el-button>
            <el-button type="primary" link @click="handleResetUserPassword(scope.row)">
              重置密码
            </el-button>
            <el-button type="danger" link @click="handleDelete(scope.row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination :current-page="queryParams.pageNum" :page-sizes="[10, 20, 50, 100]"
          :page-size="queryParams.pageSize" layout="total, sizes, prev, pager, next, jumper" :total="total"
          @size-change="handleSizeChange" @current-change="handleCurrentChange" />
      </div>
    </div>

    
    <el-dialog :title="dialogTitle" v-model="userFormVisible" width="500px" append-to-body destroy-on-close
      @closed="resetUserForm">
      <el-form ref="userFormRef" :model="userForm" :rules="userFormRules" label-width="100px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" placeholder="请输入用户名" :disabled="userForm.id !== undefined" />
        </el-form-item>
        <el-form-item label="昵称" prop="name">
          <el-input v-model="userForm.name" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="userForm.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="头像">
          <div class="avatar-upload-container">
            <el-avatar :size="72" :src="avatarPreviewSrc" class="form-avatar">
              {{ getAvatarText(userForm) }}
            </el-avatar>
            <div class="avatar-upload-actions">
              <el-upload class="avatar-uploader" :auto-upload="false" :show-file-list="false"
                :on-change="handleAvatarSelect" :disabled="avatarUploading">
                <el-button type="primary" plain :loading="avatarUploading">
                  {{ avatarUploading ? '上传中...' : '修改头像' }}
                </el-button>
              </el-upload>
              <span class="upload-tip">支持 jpg/png，大小不超过 2MB</span>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="角色" prop="roleType">
          <el-select v-model="userForm.roleType" placeholder="请选择角色">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="图书管理员" value="LIBRARIAN" />
            <el-option label="普通用户" value="USER" />
          </el-select>
        </el-form-item>
        <el-form-item label="密码" prop="password" v-if="!userForm.id">
          <el-input v-model="userForm.password" placeholder="请输入密码" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword" v-if="!userForm.id">
          <el-input v-model="userForm.confirmPassword" placeholder="请再次输入密码" type="password" show-password />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="userForm.status">
            <el-radio :label="1">正常</el-radio>
            <el-radio :label="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="userFormVisible = false">取 消</el-button>
          <el-button type="primary" @click="submitUserForm">确 定</el-button>
        </div>
      </template>
    </el-dialog>

    
    <el-dialog title="重置密码" v-model="resetPasswordVisible" width="500px" append-to-body>
      <el-form ref="resetPasswordFormRef" :model="resetPasswordForm" :rules="resetPasswordRules" label-width="100px">
        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="resetPasswordForm.newPassword"
            placeholder="请输入新密码"
            type="password"
            :show-password="true"
            class="admin-pwd-with-toggle"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="resetPasswordForm.confirmPassword"
            placeholder="请再次输入新密码"
            type="password"
            :show-password="true"
            class="admin-pwd-with-toggle"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="resetPasswordVisible = false">取 消</el-button>
          <el-button type="primary" @click="submitResetPassword">确 定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Delete, Search, Refresh } from '@element-plus/icons-vue';
import request from '@/utils/request';

const loading = ref(false);
const userList = ref([]);
const total = ref(0);
const selectedRows = ref([]);
const userFormRef = ref(null);
const resetPasswordFormRef = ref(null);
const userFormVisible = ref(false);
const resetPasswordVisible = ref(false);
const avatarUploading = ref(false);
const avatarPreviewSrc = ref('');
const pendingAvatarFile = ref(null);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  username: '',
  roleType: '',
  status: undefined
});

const userForm = reactive({
  id: undefined,
  username: '',
  name: '',
  email: '',
  avatar: '',
  roleType: 'USER',
  password: '',
  confirmPassword: '',
  status: 1
});

const resetPasswordForm = reactive({
  userId: null,
  newPassword: '',
  confirmPassword: ''
});

const dialogTitle = computed(() => {
  return userForm.id ? '编辑用户' : '新增用户';
});

const validateConfirmPassword = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入密码'));
  } else if (value !== userForm.password) {
    callback(new Error('两次输入密码不一致!'));
  } else {
    callback();
  }
};

const validateResetConfirmPassword = (rule, value, callback) => {
  if (value === '') {
    callback(new Error('请再次输入新密码'));
  } else if (value !== resetPasswordForm.newPassword) {
    callback(new Error('两次输入密码不一致!'));
  } else {
    callback();
  }
};

const emailPattern = /^[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)*@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/;

const userFormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度应在3到20个字符之间', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度应在2到20个字符之间', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { pattern: emailPattern, message: '请输入有效的邮箱地址', trigger: 'blur' }
  ],
  roleType: [
    { required: true, message: '请选择角色', trigger: 'change' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度应在6到20个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
};

const resetPasswordRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度应在6到20个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    { validator: validateResetConfirmPassword, trigger: 'blur' }
  ]
};

const getUserList = async () => {
  try {
    loading.value = true;
    
    const params = {
      username: queryParams.username,
      roleType: queryParams.roleType,
      status: queryParams.status,
      currentPage: queryParams.pageNum,
      size: queryParams.pageSize
    };
    await request.get('/user/page', params, {
      showDefaultMsg: false,
      onSuccess: (res) => {
        userList.value = res.records || [];
        total.value = res.total || 0;
      },
      onError: (error) => {
        console.error('获取用户列表失败:', error);
        ElMessage.error('获取用户列表失败');
      }
    });
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  queryParams.pageNum = 1;
  getUserList();
};

const resetQuery = () => {
  queryParams.username = '';
  queryParams.roleType = '';
  queryParams.status = undefined;
  queryParams.pageNum = 1;
  getUserList();
};

const handleSelectionChange = (selection) => {
  selectedRows.value = selection;
};

const handleStatusChange = async (row) => {
  try {
    
    await request.put(`/user/${row.id}/status?status=${row.status}`, null, {
      successMsg: `用户 "${row.username}" 状态已${row.status === 1 ? '启用' : '禁用'}`,
      onError: (error) => {
        console.error('更新用户状态失败:', error);
        
        row.status = row.status === 1 ? 0 : 1;
      }
    });
  } catch (error) {
    
    row.status = row.status === 1 ? 0 : 1;
  }
};

const handleCurrentChange = (page) => {
  queryParams.pageNum = page;
  getUserList();
};

const handleSizeChange = (size) => {
  queryParams.pageSize = size;
  queryParams.pageNum = 1;
  getUserList();
};

const handleAddUser = () => {
  resetUserForm();
  userFormVisible.value = true;
};

const setAvatarPreview = (src) => {
  if (avatarPreviewSrc.value && avatarPreviewSrc.value.startsWith('blob:')) {
    URL.revokeObjectURL(avatarPreviewSrc.value);
  }
  avatarPreviewSrc.value = src || '';
};

const resetUserForm = () => {
  if (userFormRef.value) {
    userFormRef.value.resetFields();
  }

  userForm.id = undefined;
  userForm.username = '';
  userForm.name = '';
  userForm.email = '';
  userForm.avatar = '';
  userForm.roleType = 'USER';
  userForm.password = '';
  userForm.confirmPassword = '';
  userForm.status = 1;
  pendingAvatarFile.value = null;
  setAvatarPreview('');
};

const handleEdit = (row) => {
  userForm.id = row.id;
  userForm.username = row.username;
  userForm.name = row.name;
  userForm.email = row.email;
  userForm.avatar = row.avatar || '';
  userForm.roleType = row.roleType;
  userForm.status = row.status;
  pendingAvatarFile.value = null;
  userFormVisible.value = true;
  nextTick(() => {
    setAvatarPreview(row.avatar ? `/api${row.avatar}` : '');
  });
};

const getAvatarText = (user) => {
  const text = (user?.name || user?.username || '?').trim();
  return text.charAt(0).toUpperCase();
};

const handleAvatarSelect = (file) => {
  if (!file?.raw) return;

  const isImage = ['image/jpeg', 'image/png', 'image/jpg'].includes(file.raw.type);
  const isLt2M = file.raw.size / 1024 / 1024 < 2;

  if (!isImage) {
    ElMessage.error('头像只能上传 JPG 或 PNG 格式');
    return;
  }

  if (!isLt2M) {
    ElMessage.error('头像大小不能超过 2MB');
    return;
  }

  pendingAvatarFile.value = file.raw;
  setAvatarPreview(URL.createObjectURL(file.raw));
};

const uploadAvatarIfNeeded = async () => {
  if (!pendingAvatarFile.value) return userForm.avatar;

  const formData = new FormData();
  formData.append('file', pendingAvatarFile.value);
  avatarUploading.value = true;

  try {
    const res = await request.post('/file/upload/img', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      showDefaultMsg: false
    });
    userForm.avatar = res;
    pendingAvatarFile.value = null;
    setAvatarPreview(res ? `/api${res}` : '');
    return res;
  } finally {
    avatarUploading.value = false;
  }
};

const handleDelete = (row) => {
  ElMessageBox.confirm(`确定要删除用户 "${row.username}" 吗?`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      
      await request.delete(`/user/delete/${row.id}`, {
        successMsg: '删除成功',
        onSuccess: () => {
          getUserList();
        },
        onError: (error) => {
          console.error('删除用户失败:', error);
          ElMessage.error('删除用户失败');
        }
      });
    } catch (error) {
      
    }
  }).catch(() => {
    
  });
};

const handleBatchDelete = () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请至少选择一条记录');
    return;
  }

  const usernames = selectedRows.value.map(row => row.username).join(', ');
  const userIds = selectedRows.value.map(row => row.id);

  ElMessageBox.confirm(`确定要删除以下用户吗? ${usernames}`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(async () => {
    try {
      
      await request.post('/user/batch-delete', { ids: userIds }, {
        successMsg: '批量删除成功',
        onSuccess: () => {
          getUserList();
        },
        onError: (error) => {
          console.error('批量删除用户失败:', error);
          ElMessage.error('批量删除用户失败');
        }
      });
    } catch (error) {
      
    }
  }).catch(() => {
    
  });
};

const submitUserForm = async () => {
  await userFormRef.value.validate(async (valid) => {
    if (!valid) return;

    try {
      await uploadAvatarIfNeeded();

      if (userForm.id) {
        
        const updateData = {
          name: userForm.name,
          email: userForm.email,
          avatar: userForm.avatar,
          roleType: userForm.roleType,
          status: userForm.status
        };

        
        await request.put(`/user/${userForm.id}`, updateData, {
          successMsg: '修改成功',
          onSuccess: () => {
            userFormVisible.value = false;
            getUserList();
          },
          onError: (error) => {
            console.error('修改用户失败:', error);
            ElMessage.error(error.message || '修改失败');
          }
        });
      } else {
        
        
        await request.post('/user/add', userForm, {
          successMsg: '新增成功',
          onSuccess: () => {
            userFormVisible.value = false;
            getUserList();
          },
          onError: (error) => {
            console.error('新增用户失败:', error);
            ElMessage.error(error.message || '新增失败');
          }
        });
      }
    } catch (error) {
      
    }
  });
};

const handleResetUserPassword = (row) => {
  resetPasswordForm.userId = row.id;
  resetPasswordForm.newPassword = '';
  resetPasswordForm.confirmPassword = '';
  resetPasswordVisible.value = true;

  if (resetPasswordFormRef.value) {
    resetPasswordFormRef.value.resetFields();
  }
};

const submitResetPassword = async () => {
  await resetPasswordFormRef.value.validate(async (valid) => {
    if (!valid) return;
    const params = {
      userId: resetPasswordForm.userId,
      newPassword: resetPasswordForm.newPassword
    }
    try {
      
      await request.post('/user/forget', params, {
        successMsg: '密码重置成功',
        onSuccess: () => {
          resetPasswordVisible.value = false;
        },
        onError: (error) => {
          console.error('重置密码失败:', error);
          ElMessage.error(error.message || '重置密码失败');
        }
      });
    } catch (error) {
      
    }
  });
};

const formatDateTime = (dateTime) => {
  if (!dateTime) return '';

  const date = new Date(dateTime);

  
  if (isNaN(date.getTime())) return dateTime;

  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  const hours = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  const seconds = String(date.getSeconds()).padStart(2, '0');

  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;
};

onMounted(() => {
  getUserList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.user-management-container {
  padding: $space-lg;

  :deep(.el-table th.el-table__cell) {
    background-color: $color-bg-page;
    color: $color-text-secondary;
    font-weight: 600;
  }

  .page-header {
    margin-bottom: $space-lg;
    padding: 18px $space-lg;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: $space-md;
    @include section-title-bar;

    .header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-top: $space-lg;
    }

    .header-content {
      display: flex;
      flex-direction: column;
    }

    .page-title {
      margin: 0 0 $space-xs 0;
      font-size: 24px;
      font-weight: 600;
      color: $color-text-primary;
    }

    .page-subtitle {
      margin: 0;
      font-size: $text-sm;
      color: $color-text-secondary;
    }

    .result-chip {
      flex-shrink: 0;
      padding: 8px 14px;
      border-radius: $radius-full;
      background: rgba($color-primary, 0.08);
      color: $color-primary;
      font-size: $text-sm;
      font-weight: 600;
    }
  }

  .search-wrapper {
    @include card($radius-md);
    margin-bottom: $space-lg;
    padding: $space-lg;

    .search-form {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      row-gap: $space-md;

      :deep(.el-form-item) {
        display: flex;
        align-items: center;
        margin-bottom: 0;
      }

      :deep(.el-form-item__label) {
        display: flex;
        align-items: center;
        height: 32px;
        line-height: 32px;
        padding-bottom: 0;
      }

      :deep(.el-form-item__content) {
        display: flex;
        align-items: center;
        min-height: 32px;
        line-height: 32px;
      }

      .batch-actions {
        margin-left: auto;

        :deep(.el-button) {
          min-height: 36px;
          border-radius: $radius-md;
          box-shadow: 0 8px 18px rgba($color-primary, 0.12);
        }

        .batch-delete-btn {
          margin-left: $space-sm;
          box-shadow: 0 8px 18px rgba($color-danger, 0.12);
        }
      }
    }
  }

  .table-container {
    @include card($radius-md);
    padding: $space-lg;
    overflow-x: auto;

    :deep(.el-table) {
      min-width: 1080px;
    }
  }

  .pagination {
    margin-top: $space-lg;
    display: flex;
    justify-content: flex-end;
  }

  @media (max-width: 992px) {
    .page-header {
      flex-direction: column;
      align-items: flex-start;
    }

    .batch-actions {
      margin-left: 0 !important;
    }
  }
}

.user-avatar {
  background: linear-gradient(135deg, $color-primary-light 0%, $color-primary 100%);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 8px 20px rgba($color-primary, 0.18);
}

.avatar-upload-container {
  display: flex;
  align-items: center;
  gap: $space-md;
}

.form-avatar {
  background: linear-gradient(135deg, $color-primary-light 0%, $color-primary 100%);
  color: #fff;
  font-weight: 600;
  box-shadow: 0 10px 24px rgba($color-primary, 0.22);
  flex-shrink: 0;
}

.avatar-upload-actions {
  display: flex;
  flex-direction: column;
  gap: $space-xs;
}

.avatar-uploader {
  display: inline-flex;
}

.upload-tip {
  color: $color-text-secondary;
  font-size: $text-xs;
  line-height: 1.4;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: $space-sm;
}

:deep(.admin-pwd-with-toggle .el-input__wrapper) {
  padding-inline-end: 11px;
}
</style>
