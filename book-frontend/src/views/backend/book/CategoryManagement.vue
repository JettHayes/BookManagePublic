<!-- Frontend component for CategoryManagement. -->
<template>
  <div class="category-management-container">
    <div class="page-header">
      <div class="header-content">
        <h2 class="page-title">图书分类管理</h2>
        <p class="page-subtitle">管理系统中的图书分类</p>
      </div>
      <div class="header-actions">
        <el-button type="primary" @click="showAddDialog">
          <el-icon>
            <Plus />
          </el-icon>添加分类
        </el-button>
      </div>
    </div>

    <div class="content-wrapper">
      <div class="category-tree-container">
        <el-card class="tree-card" shadow="never">
          <template #header>
            <div class="card-header">
              <span>分类列表</span>
              <el-button type="success" size="small" @click="refreshCategoryTree">
                <el-icon>
                  <RefreshRight />
                </el-icon>刷新
              </el-button>
            </div>
          </template>
          <div class="tree-content">
            <el-tree ref="categoryTreeRef" :data="categoryTree" node-key="id" :props="defaultProps" default-expand-all
              :expand-on-click-node="false" highlight-current @node-click="handleNodeClick" v-loading="loading">
              <template #default="{ node, data }">
                <div class="custom-tree-node">
                  <span class="node-label">
                    <el-icon v-if="data.children && data.children.length">
                      <Folder />
                    </el-icon>
                    <el-icon v-else>
                      <Document />
                    </el-icon>
                    {{ node.label }}
                    <span class="sort-badge">{{ getCategoryLevel(data.id) }}级 / #{{ data.sort || 0 }}</span>
                  </span>
                  <span class="tree-node-actions">
                    <el-button type="primary" link size="small" @click.stop="handleAddChild(data)">
                      添加子类
                    </el-button>
                    <el-button type="primary" link size="small" @click.stop="handleEdit(data)">
                      编辑
                    </el-button>
                    <el-button type="danger" link size="small" @click.stop="handleDelete(node, data)">
                      删除
                    </el-button>
                  </span>
                </div>
              </template>
            </el-tree>
          </div>
        </el-card>
      </div>

      <div class="category-details-container">
        <el-card class="details-card" shadow="never" v-if="currentCategory">
          <template #header>
            <div class="card-header">
              <span>分类详情</span>
              <el-button type="primary" size="small" @click="handleEdit(currentCategory)">
                <el-icon>
                  <Edit />
                </el-icon>编辑
              </el-button>
            </div>
          </template>
          <div class="category-info">
            <el-descriptions :column="1" border>
              <el-descriptions-item label="分类ID">{{ currentCategory.id }}</el-descriptions-item>
              <el-descriptions-item label="分类名称">{{ currentCategory.name }}</el-descriptions-item>
              <el-descriptions-item label="父分类">
                <el-tag size="small" :type="currentCategory.parentId ? 'info' : 'success'">
                  {{ getParentCategoryName(currentCategory.parentId) }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="级别">
                <el-tag size="small" type="warning">{{ getCategoryLevel(currentCategory.id) }} 级分类</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="排序号">{{ currentCategory.sort || 0 }}</el-descriptions-item>
              <el-descriptions-item label="创建时间"><span class="time-text">{{ formatDateTime(currentCategory.createTime)
                  }}</span></el-descriptions-item>
              <el-descriptions-item label="更新时间"><span class="time-text">{{ formatDateTime(currentCategory.updateTime)
                  }}</span></el-descriptions-item>
            </el-descriptions>
          </div>
        </el-card>

        
        <el-empty v-else description="请从左侧选择一个分类查看详情" class="empty-details">
          <el-button type="primary" @click="showAddDialog">或者新建一个分类</el-button>
        </el-empty>
      </div>
    </div>

    
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑分类' : addAsChild ? '添加子分类' : '添加分类'" width="500px"
      destroy-on-close>
      <el-form ref="categoryFormRef" :model="categoryForm" :rules="categoryRules" label-width="100px">
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="categoryForm.name" placeholder="请输入分类名称"></el-input>
        </el-form-item>
        <el-form-item label="父分类" prop="parentId">
          <el-tree-select v-model="categoryForm.parentId" :data="categorySelectTree" :props="defaultProps"
            :render-after-expand="false" check-strictly value-key="id" default-expand-all placeholder="请选择父分类（不选则为顶级分类）"
            clearable style="width: 100%"></el-tree-select>
        </el-form-item>
        <el-form-item label="排序号" prop="sort">
          <el-input-number v-model="categoryForm.sort" :min="0" style="width: 100%"></el-input-number>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitCategoryForm" :loading="submitLoading">保存</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Edit, RefreshRight, Folder, Document } from '@element-plus/icons-vue';
import request from '@/utils/request';

const loading = ref(false);
const submitLoading = ref(false);
const dialogVisible = ref(false);
const isEdit = ref(false);
const addAsChild = ref(false);
const categoryTree = ref([]);
const flatCategories = ref([]);
const categoryTreeRef = ref(null);
const categoryFormRef = ref(null);
const currentCategory = ref(null);

const defaultProps = {
  children: 'children',
  label: 'name'
};

const categoryForm = reactive({
  id: null,
  name: '',
  parentId: null,
  sort: 0
});

const categoryRules = {
  name: [
    { required: true, message: '请输入分类名称', trigger: 'blur' },
    { max: 50, message: '分类名称长度不能超过50个字符', trigger: 'blur' }
  ],
  parentId: [
    {
      validator: (rule, value, callback) => {
        if (value) {
          
          const parentCategory = flatCategories.value.find(item => item.id === value);
          if (parentCategory) {
            
            const grandParent = flatCategories.value.find(item => item.id === parentCategory.parentId);
            
            if (grandParent && grandParent.parentId) {
              callback(new Error('分类最多支持三级'));
              return;
            }
          }
        }
        callback();
      },
      trigger: 'change'
    }
  ],
  sort: [
    { required: true, message: '请输入排序号', trigger: 'blur' }
  ]
};

const categorySelectTree = computed(() => {
  if (!isEdit.value) {
    return categoryTree.value;
  }

  
  const cloneData = JSON.parse(JSON.stringify(categoryTree.value));

  
  const removeCurrentAndChildren = (tree, id) => {
    return tree.filter(node => {
      if (node.id === id) {
        return false;
      }
      if (node.children && node.children.length > 0) {
        node.children = removeCurrentAndChildren(node.children, id);
      }
      return true;
    });
  };

  return removeCurrentAndChildren(cloneData, categoryForm.id);
});

onMounted(() => {
  fetchCategoryTree();
});

const fetchCategoryTree = async () => {
  loading.value = true;
  try {
    const res = await request.get('/book/category/tree');
    categoryTree.value = res || [];

    
    flatCategories.value = flattenTree(categoryTree.value);
  } catch (error) {
    console.error('获取分类树失败:', error);
  } finally {
    loading.value = false;
  }
};

const flattenTree = (tree) => {
  const result = [];

  const flatten = (nodes) => {
    nodes.forEach(node => {
      result.push({
        id: node.id,
        name: node.name,
        parentId: node.parentId
      });

      if (node.children && node.children.length > 0) {
        flatten(node.children);
      }
    });
  };

  flatten(tree);
  return result;
};

const refreshCategoryTree = () => {
  fetchCategoryTree();
  currentCategory.value = null;
};

const getParentCategoryName = (parentId) => {
  if (!parentId) return '无（顶级分类）';

  const parent = flatCategories.value.find(item => item.id === parentId);
  return parent ? parent.name : '未知';
};

const handleNodeClick = (data) => {
  currentCategory.value = data;
};

const showAddDialog = () => {
  isEdit.value = false;
  addAsChild.value = false;
  resetCategoryForm();
  dialogVisible.value = true;
};

const getCategoryLevel = (categoryId) => {
  if (!categoryId) return 1; 

  const category = flatCategories.value.find(item => item.id === categoryId);
  if (!category) return 1;

  if (!category.parentId) return 1; 

  const parentCategory = flatCategories.value.find(item => item.id === category.parentId);
  if (!parentCategory || !parentCategory.parentId) return 2; 

  return 3; 
};

const handleAddChild = (data) => {
  
  const level = getCategoryLevel(data.id);
  if (level >= 3) {
    ElMessage.warning('最多只能创建三级分类');
    return;
  }

  isEdit.value = false;
  addAsChild.value = true;
  resetCategoryForm();
  categoryForm.parentId = data.id;
  dialogVisible.value = true;
};

const handleEdit = (data) => {
  isEdit.value = true;
  addAsChild.value = false;
  resetCategoryForm();

  categoryForm.id = data.id;
  categoryForm.name = data.name;
  categoryForm.parentId = data.parentId;
  categoryForm.sort = data.sort || 0;

  dialogVisible.value = true;
};

const handleDelete = (node, data) => {
  
  if (data.children && data.children.length > 0) {
    ElMessage.warning('该分类下有子分类，无法删除');
    return;
  }

  ElMessageBox.confirm(
    `确定要删除分类"${data.name}"吗？`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  )
    .then(async () => {
      try {
        await request.delete(`/book/category/${data.id}`, {
          successMsg: '删除成功'
        });

        
        await fetchCategoryTree();

        
        if (currentCategory.value && currentCategory.value.id === data.id) {
          currentCategory.value = null;
        }
      } catch (error) {
        console.error('删除失败:', error);
      }
    })
    .catch(() => {
      ElMessage.info('已取消删除');
    });
};

const resetCategoryForm = () => {
  categoryForm.id = null;
  categoryForm.name = '';
  categoryForm.parentId = null;
  categoryForm.sort = 0;
};

const submitCategoryForm = () => {
  categoryFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        if (isEdit.value) {
          
          await request.put(`/book/category/${categoryForm.id}`, categoryForm, {
            successMsg: '编辑成功'
          });
        } else {
          
          await request.post('/book/category/add', categoryForm, {
            successMsg: '添加成功'
          });
        }

        dialogVisible.value = false;

        
        await fetchCategoryTree();
      } catch (error) {
        console.error('保存失败:', error);
      } finally {
        submitLoading.value = false;
      }
    } else {
      ElMessage.warning('请正确填写表单');
      return false;
    }
  });
};

const formatDateTime = (datetime) => {
  if (!datetime) return '未知';

  const date = new Date(datetime);
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  const hours = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  const seconds = String(date.getSeconds()).padStart(2, '0');

  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;
};

</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.category-management-container {
  padding: $space-lg;

  :deep(.el-descriptions__table) {
    border-radius: $radius-md;
    overflow: hidden;
  }

  .page-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: $space-lg;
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
        color: $color-text-secondary;
        font-size: $text-sm;
      }
    }

    .header-actions {
      display: flex;
      gap: $space-sm;
      padding-right: 4px;

      :deep(.el-button) {
        min-height: 36px;
        border-radius: $radius-md;
        box-shadow: 0 8px 18px rgba($color-primary, 0.12);
      }
    }
  }

  .content-wrapper {
    display: flex;
    gap: $space-lg;
    @include card($radius-md);
    padding: $space-lg;
    min-height: calc(100vh - 200px);

    .category-tree-container {
      flex: 0 0 400px;
      border-right: 1px solid $color-border-light;
      padding-right: $space-lg;

      .tree-card {
        height: 100%;
        border: none;
        background: transparent;

        :deep(.el-card__header) {
          padding: 15px 0;
          border-bottom: 1px solid transparent;
        }

        :deep(.el-card__body) {
          padding: 10px 0;
        }

        .card-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-weight: 600;
          font-size: $text-base;
          color: $color-text-primary;

          :deep(.el-button) {
            min-height: 34px;
            border-radius: $radius-md;
            box-shadow: 0 8px 18px rgba($color-success, 0.14);
          }
        }

        .tree-content {
          margin-top: 10px;

          .custom-tree-node {
            width: 100%;
            display: flex;
            justify-content: space-between;
            align-items: center;
            padding-right: 8px;
            font-size: $text-sm;

            .node-label {
              display: flex;
              align-items: center;
              gap: 6px;

              .sort-badge {
                display: inline-flex;
                align-items: center;
                padding: 0 6px;
                height: 20px;
                border-radius: $radius-md;
                background-color: $color-bg-page;
                color: $color-text-tertiary;
                font-size: $text-xs;
                line-height: 20px;
              }

              .el-icon {
                color: $color-text-secondary;
                font-size: $text-base;
              }
            }

            .tree-node-actions {
              opacity: 0;
              transition: opacity $duration-fast $ease-default;

              .el-button {
                padding: 0 4px;
              }
            }

            &:hover .tree-node-actions {
              opacity: 1;
            }
          }

          :deep(.el-tree-node__content) {
            height: 36px;
            border-radius: $radius-sm;
            margin-bottom: 4px;

            &:hover {
              background-color: $color-bg-subtle;
            }
          }

          :deep(.el-tree-node.is-current > .el-tree-node__content) {
            background: linear-gradient(90deg, $color-primary-light 0%, rgba($color-primary, 0.05) 100%);
            color: $color-primary;
            font-weight: 500;

            .el-icon {
              color: $color-primary;
            }
          }
        }
      }
    }

    .category-details-container {
      flex: 1;
      padding-left: 10px;
      display: flex;
      align-items: flex-start;
      justify-content: center;

      .details-card {
        border: none;
        width: 100%;
        background: transparent;

        :deep(.el-card__header) {
          padding: 15px 0;
          border-bottom: 1px dashed $color-border-light;
        }

        :deep(.el-card__body) {
          padding: 20px 0;
        }

        .card-header {
          display: flex;
          justify-content: space-between;
          align-items: center;
          font-weight: 600;
          font-size: $text-base;
          color: $color-text-primary;

          :deep(.el-button) {
            min-height: 34px;
            border-radius: $radius-md;
            box-shadow: 0 8px 18px rgba($color-primary, 0.14);
          }
        }

        .category-info {
          :deep(.el-descriptions__label) {
            width: 120px;
            color: $color-text-secondary;
            font-weight: bold;
            justify-content: flex-end;
          }

          :deep(.el-descriptions__content) {
            color: $color-text-primary;
          }

          .time-text {
            color: $color-text-tertiary;
            font-family: monospace;
          }
        }
      }

      .empty-details {
        margin-top: 0;
        width: 100%;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        min-height: calc(100vh - 260px);
        position: sticky;
        top: 0;

        :deep(.el-empty__description) {
          color: $color-text-secondary;
        }

        :deep(.el-button) {
          min-height: 36px;
          padding: 0 16px;
          border-radius: $radius-md;
          box-shadow: 0 8px 18px rgba($color-primary, 0.12);
        }
      }
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: $space-sm;
}

@media (max-width: 992px) {
  .category-management-container .content-wrapper {
    flex-direction: column;

    .category-tree-container {
      flex: none;
      width: 100%;
      border-right: none;
      border-bottom: 1px solid $color-border-light;
      padding-right: 0;
      padding-bottom: 20px;
    }

    .category-details-container {
      padding-left: 0;
      padding-top: 20px;
    }
  }
}
</style>
