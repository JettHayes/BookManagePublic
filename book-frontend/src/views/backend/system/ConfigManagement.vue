<!-- Frontend component for ConfigManagement. -->
<template>
  <div class="config-management-container">
    <div class="page-header">
      <div class="header-content">
        <h2 class="page-title">借阅配置管理</h2>
        <p class="page-subtitle">管理系统中的借阅配置</p>
      </div>
      <div class="header-actions">
        <el-button type="primary" plain @click="refreshConfigList">
          <el-icon><Refresh /></el-icon>
          刷新数据
        </el-button>
      </div>
    </div>

    <div class="content-wrapper">
      <div class="config-grid-wrapper">
        <div v-loading="loading" class="config-grid">
            <div class="borrow-config-item" v-for="config in filteredConfigList" :key="config.configKey">
              <div class="config-header">
                <div class="config-title-wrap">
                  <div class="icon-wrapper">
                    <el-icon class="config-icon">
                      <Setting />
                    </el-icon>
                  </div>
                  <div class="title-core">
                    <h3 class="config-title">{{ getConfigTitle(config.configKey) }}</h3>
                    <p class="config-desc">{{ config.description || '系统借阅核心参数' }}</p>
                  </div>
                </div>
                <el-button class="edit-btn" type="primary" link @click="handleEdit(config)">
                  <el-icon>
                    <Edit />
                  </el-icon>
                  编辑
                </el-button>
              </div>

              <div class="config-body">
                <div class="value-display">
                  <div class="current">
                    <span class="num">{{ config.configValue }}</span>
                    <span class="unit">{{ getUnitByKey(config.configKey) }}</span>
                  </div>
                  <div class="divider">/</div>
                  <div class="maximum">
                    <span class="label">上限</span>
                    <span class="num">{{ getMaxValueByKey(config.configKey) }}</span>
                  </div>
                </div>

                <div class="progress-wrap">
                  <div class="progress-track">
                    <div class="progress-fill" :style="{
                      width: getPercentage(config.configValue, getMaxValueByKey(config.configKey)) + '%',
                      backgroundColor: getPercentageColor(getPercentage(config.configValue, getMaxValueByKey(config.configKey)))
                    }">
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div v-if="filteredConfigList.length === 0 && !loading" class="no-config">
              <el-empty description="未找到借阅相关配置">
                <el-button type="primary" @click="createDefaultConfigs">创建默认配置</el-button>
              </el-empty>
            </div>
          </div>
        </div>
    </div>

    
    <el-dialog v-model="dialogVisible" title="编辑借阅配置" width="40%" destroy-on-close>
      <el-form ref="configFormRef" :model="configForm" :rules="configRules" label-width="100px">
        <el-form-item label="配置值" prop="configValue">
          <el-input-number v-model="configForm.configValue" :min="1" :max="getMaxValueByKey(configForm.configKey)"
            controls-position="right" style="width: 100%">
          </el-input-number>
        </el-form-item>
        <el-form-item label="范围说明">
          <el-text type="info">可设置范围：1 - {{ getMaxValueByKey(configForm.configKey) }}</el-text>
        </el-form-item>
        <el-form-item label="描述" prop="description">
          <el-input v-model="configForm.description" type="textarea" placeholder="请输入配置描述" :disabled="true"></el-input>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitConfigForm" :loading="submitLoading">
            保存
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue';
import { ElMessage } from 'element-plus';
import request from '@/utils/request';
import { Setting, Edit, Refresh } from '@element-plus/icons-vue';

const loading = ref(false);
const submitLoading = ref(false);
const dialogVisible = ref(false);
const configList = ref([]);
const configFormRef = ref(null);

const borrowConfigKeys = [
  'borrow.max_days',
  'borrow.max_books',
  'borrow.max_renew',
  'borrow.expiry_reminder_days'
];

const configDescriptions = {
  'borrow.max_days': '最大借阅天数',
  'borrow.max_books': '单用户最大借阅数量',
  'borrow.max_renew': '最大续借次数',
  'borrow.expiry_reminder_days': '借阅到期提醒天数'
};

const configMaxValues = {
  'borrow.max_days': 180,  
  'borrow.max_books': 20,  
  'borrow.max_renew': 5,   
  'borrow.expiry_reminder_days': 30
};

const getConfigTitle = (key) => {
  return configDescriptions[key] || key;
};

const getMaxValueByKey = (key) => {
  return configMaxValues[key] || 999;
};

const getUnitByKey = (key) => {
  if (key.includes('days')) return '天';
  if (key.includes('books')) return '本';
  if (key.includes('renew')) return '次';
  return '';
};

const getPercentage = (val, max) => {
  const current = Number(val) || 0;
  const maximum = Number(max) || 1;
  const pct = (current / maximum) * 100;
  return Math.min(Math.max(pct, 0), 100);
};

const getPercentageColor = (pct) => {
  if (pct <= 50) return '#059669'; 
  if (pct <= 80) return '#D97706'; 
  return '#DC2626'; 
};

const filteredConfigList = computed(() => {
  return configList.value.filter(config => borrowConfigKeys.includes(config.configKey));
});

const configForm = reactive({
  id: null,
  configKey: '',
  configValue: '',
  description: ''
});

const configRules = {
  configValue: [
    { required: true, message: '请输入配置值', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (isNaN(value) || parseInt(value) <= 0) {
          callback(new Error('请输入大于0的数字'));
        } else {
          callback();
        }
      },
      trigger: 'blur'
    }
  ]
};

onMounted(() => {
  fetchConfigList();
});

const fetchConfigList = async () => {
  loading.value = true;
  try {
    const res = await request.get('/system/config/list');
    configList.value = res || [];

    
    if (filteredConfigList.value.length === 0) {
      ElMessage.info('未找到借阅相关配置，可以点击创建默认配置');
    }
  } catch (error) {
    console.error('获取配置列表失败:', error);
    ElMessage.error('获取配置列表失败');
  } finally {
    loading.value = false;
  }
};

const refreshConfigList = () => {
  fetchConfigList();
};

const createDefaultConfigs = async () => {
  loading.value = true;
  try {
    const defaultConfigs = [
      {
        configKey: 'borrow.max_days',
        configValue: '30',
        description: '最大借阅天数'
      },
      {
        configKey: 'borrow.max_books',
        configValue: '5',
        description: '单用户最大借阅数量'
      },
      {
        configKey: 'borrow.max_renew',
        configValue: '2',
        description: '最大续借次数'
      },
      {
        configKey: 'borrow.expiry_reminder_days',
        configValue: '7',
        description: '借阅到期提醒天数'
      }
    ];

    for (const config of defaultConfigs) {
      await request.post('/system/config/add', config);
    }

    ElMessage.success('创建默认配置成功');
    await fetchConfigList();
  } catch (error) {
    console.error('创建默认配置失败:', error);
    ElMessage.error('创建默认配置失败');
  } finally {
    loading.value = false;
  }
};

const handleEdit = (data) => {
  configForm.id = data.id;
  configForm.configKey = data.configKey;
  configForm.configValue = data.configValue;
  configForm.description = data.description;

  dialogVisible.value = true;
};

const submitConfigForm = () => {
  configFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        
        await request.put(`/system/config/${configForm.configKey}`, {
          ...configForm,
          configValue: String(configForm.configValue) 
        }, {
          successMsg: '编辑成功'
        });

        dialogVisible.value = false;

        
        await fetchConfigList();
      } catch (error) {
        console.error('保存失败:', error);
        ElMessage.error('保存失败');
      } finally {
        submitLoading.value = false;
      }
    } else {
      ElMessage.warning('请正确填写表单');
      return false;
    }
  });
};
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.config-management-container {
  padding: $space-lg;

  .page-header {
    margin-bottom: $space-lg;
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 18px $space-lg;
    @include section-title-bar;

    .header-content {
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
    }

    .header-actions {
      display: flex;
      gap: $space-sm;

      :deep(.el-button) {
        min-height: 36px;
        border-radius: $radius-md;
        box-shadow: 0 8px 18px rgba($color-primary, 0.12);
      }
    }
  }

  .content-wrapper {
    margin-top: $space-lg;

    .config-grid-wrapper {
      width: 100%;
    }

    .config-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(420px, 1fr));
      gap: 32px;
      width: 100%;

      @media (max-width: 900px) {
        grid-template-columns: 1fr;
      }

      .borrow-config-item {
        background-color: $color-bg-card;
        border: 1px solid transparent;
        border-radius: $radius-xl;
        padding: 32px;
        min-height: 220px;
        display: flex;
        flex-direction: column;
        justify-content: space-between;
        gap: $space-lg;
        box-shadow: $shadow-sm;
        transition: transform $duration-normal $ease-default, box-shadow $duration-normal $ease-default, border-color $duration-normal;

        &:hover {
          transform: translateY(-8px);
          box-shadow: $shadow-lg;
          border-color: rgba($color-primary, 0.15);

          .icon-wrapper {
            background: linear-gradient(135deg, $color-primary, $color-primary-light);

            .config-icon {
              color: $color-text-inverse !important;
            }
          }
        }

        .config-header {
          display: flex;
          justify-content: space-between;
          align-items: flex-start;

          .config-title-wrap {
            display: flex;
            align-items: center;
            gap: $space-md;

            .icon-wrapper {
              width: 48px;
              height: 48px;
              border-radius: $radius-md;
              background-color: $color-primary-lighter;
              display: flex;
              align-items: center;
              justify-content: center;
              transition: all $duration-normal $ease-default;

              .config-icon {
                color: $color-primary;
                font-size: 24px;
                transition: color $duration-normal $ease-default;
              }
            }

            .title-core {
              display: flex;
              flex-direction: column;
              gap: 4px;

              .config-title {
                margin: 0;
                font-size: $text-md;
                font-weight: 600;
                color: $color-text-primary;
              }

              .config-desc {
                margin: 0;
                font-size: $text-xs;
                color: $color-text-tertiary;
              }
            }
          }

          .edit-btn {
            font-weight: 500;
            display: flex;
            align-items: center;
            gap: 4px;
            opacity: 0.8;
            transition: opacity $duration-fast;

            &:hover {
              opacity: 1;
            }

            .el-icon {
              font-size: 16px;
            }
          }
        }

        .config-body {
          display: flex;
          flex-direction: column;
          gap: $space-md;
          background-color: $color-bg-page;
          border-radius: $radius-md;
          padding: $space-md;

          .value-display {
            display: flex;
            align-items: baseline;
            gap: $space-sm;

            .current {
              display: flex;
              align-items: baseline;
              gap: 2px;

              .num {
                font-size: 32px;
                font-weight: 700;
                font-family: $font-mono;
                color: $color-text-primary;
                letter-spacing: -1px;
                line-height: 1;
              }

              .unit {
                font-size: $text-sm;
                color: $color-text-secondary;
                font-weight: 500;
              }
            }

            .divider {
              color: $color-border;
              font-size: $text-lg;
              font-weight: 300;
              margin: 0 $space-xs;
            }

            .maximum {
              display: flex;
              align-items: baseline;
              gap: 4px;

              .label {
                font-size: $text-xs;
                color: $color-text-tertiary;
              }

              .num {
                font-size: $text-md;
                font-family: $font-mono;
                font-weight: 600;
                color: $color-text-secondary;
              }
            }
          }

          .progress-wrap {
            width: 100%;

            .progress-track {
              width: 100%;
              height: 6px;
              background-color: rgba($color-text-tertiary, 0.15);
              border-radius: $radius-full;
              overflow: hidden;

              .progress-fill {
                height: 100%;
                border-radius: $radius-full;
                transition: width 1s $ease-spring, background-color 0.5s ease;
              }
            }
          }
        }
      }
    }
  }

  .content-area {
    @include card($radius-md);
    padding: $space-lg;

    .el-tabs {
      :deep(.el-tabs__item) {
        font-size: $text-base;
        font-weight: 500;
      }

      :deep(.el-tabs__item.is-active) {
        color: $color-primary;
        font-weight: 600;
      }
    }
  }

  .config-form {
    max-width: 800px;
    padding: $space-lg 0;

    :deep(.el-form-item__label) {
      font-weight: 500;
      color: $color-text-primary;
    }

    .form-tip {
      margin-left: $space-sm;
      font-size: $text-xs;
      color: $color-text-tertiary;
    }

    .upload-container {
      display: flex;
      flex-direction: column;
      align-items: flex-start;

      .logo-uploader {
        width: 120px;
        height: 120px;
        display: flex;
        justify-content: center;
        align-items: center;
        border: 1px dashed $color-border;
        border-radius: $radius-md;
        cursor: pointer;
        position: relative;
        overflow: hidden;
        transition: border-color $duration-normal;

        &:hover {
          border-color: $color-primary;
        }

        .logo-preview {
          width: 100%;
          height: 100%;
          object-fit: contain;
          padding: $space-xs;
        }

        .upload-placeholder {
          display: flex;
          flex-direction: column;
          justify-content: center;
          align-items: center;
          color: $color-text-tertiary;

          .upload-text {
            margin-top: $space-sm;
            font-size: $text-sm;
          }
        }
      }
    }

    .form-actions {
      margin-top: 40px;
    }
  }
}

.cropper-container {
  .cropper-content {
    height: 300px;
    background-color: $color-bg-page;
  }

  .cropper-tip {
    height: 300px;
    display: flex;
    justify-content: center;
    align-items: center;
    background-color: $color-bg-page;
    color: $color-text-tertiary;
  }

  .cropper-control {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-top: 15px;

    .control-btn-group {
      display: flex;
      gap: $space-sm;
    }

    .cropper-preview {
      width: 100px;

      .preview-title {
        font-size: $text-sm;
        margin-bottom: 5px;
        color: $color-text-secondary;
      }

      .preview-img {
        width: 100px;
        height: 100px;
        border: 1px solid $color-border-light;
        object-fit: contain;
        background-color: $color-bg-page;
      }
    }
  }
}
</style>
