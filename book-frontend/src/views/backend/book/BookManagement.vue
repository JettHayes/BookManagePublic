<!-- Frontend component for BookManagement. -->
<template>
  <div class="book-management-container">
    <div class="page-header">
      <div class="header-content">
        <h2 class="page-title">图书管理</h2>
        <p class="page-subtitle">管理系统中的图书信息</p>
      </div>
      <div class="header-actions">
        <span class="result-chip">共 {{ total }} 本图书</span>
        <el-button type="primary" @click="showAddBookDialog">添加图书</el-button>
        <el-button type="warning" plain @click="importDialogVisible = true">
          <el-icon>
            <Upload />
          </el-icon>
          <span>批量导入</span>
        </el-button>
      </div>
    </div>

    <div class="search-area">
      <el-form :inline="true" :model="searchForm" class="search-form" @submit.prevent="handleSearch">
        <el-form-item label="图书标题">
          <el-input v-model="searchForm.keyword" placeholder="搜索书名" clearable @keyup.enter="handleSearch"></el-input>
        </el-form-item>
        <el-form-item label="分类">
          <el-tree-select v-model="searchForm.categoryId" :data="selectableCategoryTree" :props="categoryTreeProps"
            :render-after-expand="false" value-key="id" default-expand-all check-strictly clearable placeholder="选择末级分类"
            style="width: 220px"></el-tree-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="选择状态" clearable>
            <el-option :value="1" label="上架"></el-option>
            <el-option :value="0" label="下架"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="resetSearch">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="table-area">
      <el-table v-loading="loading" :data="bookList" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="60"></el-table-column>
        <el-table-column label="封面" width="80">
          <template #default="scope">
            <el-image style="width: 50px; height: 70px"
              :src="scope.row.coverUrl ? ('/api' + scope.row.coverUrl) : defaultCover"
              :preview-src-list="[scope.row.coverUrl ? ('/api' + scope.row.coverUrl) : defaultCover]" fit="cover"
              preview-teleported :z-index="2010"></el-image>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="书名" min-width="150" show-overflow-tooltip></el-table-column>
        <el-table-column prop="description" label="图书描述" min-width="220" show-overflow-tooltip></el-table-column>
        <el-table-column prop="author" label="作者" min-width="120" show-overflow-tooltip></el-table-column>
        <el-table-column prop="publisher" label="出版社" min-width="120" show-overflow-tooltip></el-table-column>
        <el-table-column prop="isbn" label="ISBN" min-width="120" show-overflow-tooltip></el-table-column>
        <el-table-column prop="categoryName" label="分类" width="100"></el-table-column>
        <el-table-column prop="stock" label="库存" width="80"></el-table-column>
        <el-table-column prop="borrowedCount" label="借阅次数" width="100"></el-table-column>
        <el-table-column prop="avgScore" label="评分" width="80"></el-table-column>
        <el-table-column label="状态" width="80">
          <template #default="scope">
            <el-tag :type="scope.row.status === 1 ? 'success' : 'info'">
              {{ scope.row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <el-button type="primary" link @click="handleEdit(scope.row)">编辑</el-button>
            <el-button :type="scope.row.status === 1 ? 'warning' : 'success'" link
              @click="handleToggleStatus(scope.row)">
              {{ scope.row.status === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button type="danger" link @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination background layout="total, sizes, prev, pager, next, jumper"
          :current-page="searchForm.currentPage" :page-size="searchForm.size" :page-sizes="[10, 20, 50, 100]"
          :total="total" @size-change="handleSizeChange" @current-change="handleCurrentChange"></el-pagination>
      </div>
    </div>

    
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑图书' : '添加图书'" width="60%" destroy-on-close>
      <el-form ref="bookFormRef" :model="bookForm" :rules="bookRules" label-width="100px"
        style="max-height: 60vh; overflow-y: auto;">
        <el-form-item label="ISBN" prop="isbn">
          <el-input v-model="bookForm.isbn" placeholder="请输入ISBN编号"></el-input>
        </el-form-item>
        <el-form-item label="书名" prop="title">
          <el-input v-model="bookForm.title" placeholder="请输入书名"></el-input>
        </el-form-item>
        <el-form-item label="作者" prop="author">
          <el-input v-model="bookForm.author" placeholder="请输入作者"></el-input>
        </el-form-item>
        <el-form-item label="出版社" prop="publisher">
          <el-input v-model="bookForm.publisher" placeholder="请输入出版社"></el-input>
        </el-form-item>
        <el-form-item label="出版日期" prop="publishDate">
          <el-date-picker v-model="bookForm.publishDate" type="date" placeholder="选择出版日期"
            style="width: 100%"></el-date-picker>
        </el-form-item>
        <el-form-item label="分类" prop="categoryId">
          <el-tree-select v-model="bookForm.categoryId" :data="selectableCategoryTree" :props="categoryTreeProps"
            :render-after-expand="false" value-key="id" default-expand-all check-strictly placeholder="选择末级分类"
            style="width: 100%"></el-tree-select>
        </el-form-item>
        <el-form-item label="库存" prop="stock">
          <el-input-number v-model="bookForm.stock" :min="0" style="width: 100%"></el-input-number>
        </el-form-item>
        <el-form-item label="图书封面" prop="coverUrl">
          <div class="upload-container">
            <el-upload class="cover-uploader" action="#" :show-file-list="false" :auto-upload="false"
              :on-change="handleCoverChange" accept="image/jpeg,image/png,image/jpg">
              <img v-if="coverDisplaySrc" :src="coverDisplaySrc" class="cover-preview" />
              <div v-else class="upload-placeholder">
                <el-icon>
                  <Plus />
                </el-icon>
                <div class="upload-text">点击上传</div>
              </div>
            </el-upload>
            <el-button type="primary" size="small" class="change-cover-btn" @click="showCropperDialog = true"
              v-if="bookForm.coverUrl">
              更换封面
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="图书简介" prop="description">
          <el-input v-model="bookForm.description" type="textarea" :rows="4" placeholder="请输入图书简介"></el-input>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="bookForm.status">
            <el-radio :label="1">上架</el-radio>
            <el-radio :label="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitBookForm" :loading="submitLoading">保存</el-button>
        </span>
      </template>
    </el-dialog>

    
    <el-dialog v-model="showCropperDialog" title="图片裁剪" width="600px" destroy-on-close :close-on-click-modal="false"
      @closed="handleCropperDialogClosed">
      <div class="cropper-container">
        <div v-if="imageUrl" class="cropper-content">
          <VueCropper ref="cropperRef" :img="imageUrl" :info="true" :autoCrop="true" :autoCropWidth="200"
            :autoCropHeight="280" :fixedBox="true" :fixedNumber="[5, 7]" outputType="png" :canMove="true"
            :canScale="true" :centerBox="true" />
        </div>
        <div v-else class="cropper-tip">请先选择图片</div>

        <div class="cropper-control">
          <div class="control-btn-group">
            <el-button size="small" @click="selectImage">选择图片</el-button>
            <el-button size="small" @click="rotateImage">旋转</el-button>
            <el-button size="small" @click="resetCropper">重置</el-button>
          </div>

          <div class="cropper-preview" v-if="previewUrl">
            <div class="preview-title">预览</div>
            <img :src="previewUrl" class="preview-img" />
          </div>
        </div>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showCropperDialog = false">取消</el-button>
          <el-button type="primary" @click="confirmCrop" :loading="uploadLoading">确认</el-button>
        </span>
      </template>

      
      <input type="file" ref="fileInputRef" accept="image/jpeg,image/png,image/jpg" style="display: none"
        @change="handleFileSelect" />
    </el-dialog>

    
    <el-dialog v-model="importDialogVisible" title="批量导入图书" width="600px" destroy-on-close
      @closed="handleImportDialogClosed">
      <el-alert type="info" show-icon :closable="false" style="margin-bottom: 20px;">
        <template #title>
          <div style="line-height: 1.8;">
            1. 请先点击下方「下载模板」获取最新模板，模板中包含当前可用的分类列表<br />
            2. 按模板格式填写，isbn、title、author为必填项<br />
            3. category列请填写模板中列出的分类名称，如需新分类请先到「分类管理」中创建<br />
            4. 日期格式：yyyy-MM-dd<br />
            5. stock不填默认为0
          </div>
        </template>
      </el-alert>

      <el-button type="primary" plain @click="downloadTemplate" style="margin-bottom: 20px;">
        <el-icon>
          <Download />
        </el-icon>
        <span>下载模板</span>
      </el-button>

      <el-upload ref="importUploadRef" accept=".csv" action="" :auto-upload="false" :limit="1"
        :on-change="handleImportFileChange" :on-remove="handleImportFileRemove">
        <template #trigger>
          <el-button type="primary">选择CSV文件</el-button>
        </template>
        <el-button style="margin-left: 10px;" type="success" @click="submitImport" :loading="importLoading"
          :disabled="!importFile">
          开始上传
        </el-button>
        <template #tip>
          <div class="el-upload__tip">仅支持 .csv 格式文件</div>
        </template>
      </el-upload>

      
      <div v-if="importResult" style="margin-top: 20px;">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="成功条数">
            <el-tag type="success">{{ importResult.successCount }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="失败条数">
            <el-tag type="danger">{{ importResult.failCount }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <el-table v-if="importResult.failDetails && importResult.failDetails.length > 0"
          :data="importResult.failDetails.map((msg, idx) => ({ index: idx + 1, reason: msg }))" border
          style="margin-top: 15px;" max-height="250">
          <el-table-column prop="index" label="序号" width="60" />
          <el-table-column prop="reason" label="失败原因" />
        </el-table>
      </div>

      <template #footer>
        <el-button @click="closeImportDialog">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import request from '@/utils/request';
import { Plus, Upload, Download } from '@element-plus/icons-vue';

import 'vue-cropper/dist/index.css';
import { VueCropper } from 'vue-cropper';

const loading = ref(false);
const submitLoading = ref(false);
const uploadLoading = ref(false);
const bookList = ref([]);
const total = ref(0);
const selectableCategoryTree = ref([]);
const dialogVisible = ref(false);
const importDialogVisible = ref(false);
const importLoading = ref(false);
const importFile = ref(null);
const importResult = ref(null);
const importUploadRef = ref(null);
const isEdit = ref(false);
const bookFormRef = ref(null);
const defaultCover = '/vite.svg';
const categoryTreeProps = {
  label: 'name',
  children: 'children',
  disabled: 'disabled'
};

const showCropperDialog = ref(false);
const cropperRef = ref(null);
const fileInputRef = ref(null);
const imageUrl = ref('');
const previewUrl = ref('');
const coverDisplaySrc = ref('');
const pendingCoverBlob = ref(null);

const searchForm = reactive({
  keyword: '',
  categoryId: null,
  status: null,
  currentPage: 1,
  size: 10
});

const bookForm = reactive({
  id: null,
  isbn: '',
  title: '',
  author: '',
  publisher: '',
  publishDate: '',
  categoryId: null,
  description: '',
  coverUrl: '',
  stock: 0,
  status: 1
});

const bookRules = {
  isbn: [
    { required: true, message: '请输入ISBN编号', trigger: 'blur' },
    { max: 20, message: 'ISBN编号长度不能超过20个字符', trigger: 'blur' }
  ],
  title: [
    { required: true, message: '请输入书名', trigger: 'blur' },
    { max: 100, message: '书名长度不能超过100个字符', trigger: 'blur' }
  ],
  author: [
    { max: 100, message: '作者长度不能超过100个字符', trigger: 'blur' }
  ],
  publisher: [
    { max: 100, message: '出版社长度不能超过100个字符', trigger: 'blur' }
  ],
  categoryId: [
    { required: true, message: '请选择分类', trigger: 'change' }
  ],
  stock: [
    { required: true, message: '请输入库存数量', trigger: 'blur' }
  ],
  status: [
    { required: true, message: '请选择状态', trigger: 'change' }
  ]
};

onMounted(() => {
  fetchCategories();
  fetchBooks();
});

const fetchCategories = async () => {
  try {
    const treeRes = await request.get('/book/category/tree');

    const buildSelectableTree = (nodes = []) => {
      return nodes.map(node => {
        const hasChildren = !!(node.children && node.children.length > 0);
        return {
          ...node,
          disabled: hasChildren,
          children: hasChildren ? buildSelectableTree(node.children) : []
        };
      });
    };

    selectableCategoryTree.value = buildSelectableTree(treeRes || []);
  } catch (error) {
    console.error('获取分类失败:', error);
  }
};

const fetchBooks = async () => {
  loading.value = true;
  try {
    const res = await request.get('/book/list', searchForm);
    bookList.value = res.records || [];
    total.value = res.total || 0;
  } catch (error) {
    console.error('获取图书列表失败:', error);
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  searchForm.currentPage = 1;
  fetchBooks();
};

const resetSearch = () => {
  searchForm.keyword = '';
  searchForm.categoryId = null;
  searchForm.status = null;
  searchForm.currentPage = 1;
  fetchBooks();
};

const handleSizeChange = (val) => {
  searchForm.size = val;
  fetchBooks();
};

const handleCurrentChange = (val) => {
  searchForm.currentPage = val;
  fetchBooks();
};

const showAddBookDialog = () => {
  isEdit.value = false;
  Object.keys(bookForm).forEach(key => {
    bookForm[key] = key === 'status' ? 1 : key === 'stock' ? 0 : '';
  });
  pendingCoverBlob.value = null;
  if (coverDisplaySrc.value.startsWith('blob:')) {
    URL.revokeObjectURL(coverDisplaySrc.value);
  }
  coverDisplaySrc.value = '';
  dialogVisible.value = true;
};

const handleEdit = (row) => {
  isEdit.value = true;
  Object.keys(bookForm).forEach(key => {
    bookForm[key] = row[key];
  });
  pendingCoverBlob.value = null;
  if (coverDisplaySrc.value.startsWith('blob:')) {
    URL.revokeObjectURL(coverDisplaySrc.value);
  }
  coverDisplaySrc.value = row.coverUrl ? `/api${row.coverUrl}` : '';
  dialogVisible.value = true;
};

const clearCoverPreviewBlobUrl = () => {
  if (coverDisplaySrc.value && coverDisplaySrc.value.startsWith('blob:')) {
    URL.revokeObjectURL(coverDisplaySrc.value);
  }
};

const uploadCoverIfNeeded = async () => {
  if (!pendingCoverBlob.value) return bookForm.coverUrl;

  const formData = new FormData();
  formData.append('file', pendingCoverBlob.value, 'cover.png');
  uploadLoading.value = true;

  try {
    const res = await request.post('/file/upload/img', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      showDefaultMsg: false
    });
    bookForm.coverUrl = res;
    pendingCoverBlob.value = null;
    clearCoverPreviewBlobUrl();
    coverDisplaySrc.value = res ? `/api${res}` : '';
    return res;
  } finally {
    uploadLoading.value = false;
  }
};

const handleToggleStatus = async (row) => {
  try {
    const newStatus = row.status === 1 ? 0 : 1;
    await request.put(`/book/${row.id}/status?status=${newStatus}`, null, {
      successMsg: newStatus === 1 ? '上架成功' : '下架成功'
    });
    
    fetchBooks();
  } catch (error) {
    console.error('更新状态失败:', error);
  }
};

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除《${row.title}》吗？此操作不可恢复`,
    '警告',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  )
    .then(async () => {
      try {
        await request.delete(`/book/${row.id}`, {
          successMsg: '删除成功'
        });
        
        fetchBooks();
      } catch (error) {
        console.error('删除失败:', error);
      }
    })
    .catch(() => {
      ElMessage.info('已取消删除');
    });
};

const submitBookForm = () => {
  bookFormRef.value.validate(async (valid) => {
    if (valid) {
      submitLoading.value = true;
      try {
        await uploadCoverIfNeeded();
        if (isEdit.value) {
          
          await request.put(`/book/${bookForm.id}`, bookForm, {
            successMsg: '编辑成功'
          });
        } else {
          
          await request.post('/book/add', bookForm, {
            successMsg: '添加成功'
          });
        }
        dialogVisible.value = false;
        fetchBooks();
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

const handleCoverChange = (file) => {
  if (file && file.raw) {
    
    const isImage = /\.(jpe?g|png)$/i.test(file.raw.name);
    if (!isImage) {
      ElMessage.error('请选择jpg或png格式的图片');
      return;
    }

    
    const maxSize = 5 * 1024 * 1024;
    if (file.raw.size > maxSize) {
      ElMessage.error('图片大小不能超过5MB');
      return;
    }

    imageUrl.value = URL.createObjectURL(file.raw);
    showCropperDialog.value = true;
  }
};

const selectImage = () => {
  fileInputRef.value.click();
};

const handleFileSelect = (e) => {
  const file = e.target.files[0];
  if (!file) return;

  
  const isImage = /\.(jpe?g|png)$/i.test(file.name);
  if (!isImage) {
    ElMessage.error('请选择jpg或png格式的图片');
    return;
  }

  
  const maxSize = 5 * 1024 * 1024;
  if (file.size > maxSize) {
    ElMessage.error('图片大小不能超过5MB');
    return;
  }

  imageUrl.value = URL.createObjectURL(file);

  
  e.target.value = '';
};

const rotateImage = () => {
  if (cropperRef.value) {
    cropperRef.value.rotateRight();
  }
};

const resetCropper = () => {
  if (cropperRef.value) {
    cropperRef.value.refresh();
  }
};

const handleCropperDialogClosed = () => {
  imageUrl.value = '';
  previewUrl.value = '';
  if (cropperRef.value) {
    cropperRef.value.clearCrop();
  }
};

const confirmCrop = async () => {
  if (!cropperRef.value) {
    ElMessage.warning('裁剪组件未初始化');
    return;
  }

  try {
    uploadLoading.value = true;

    
    const base64Data = await new Promise((resolve, reject) => {
      cropperRef.value.getCropBlob((blob) => {
        if (blob) {
          resolve(blob);
        } else {
          reject(new Error('获取裁剪数据失败'));
        }
      });
    });

    pendingCoverBlob.value = base64Data;
    clearCoverPreviewBlobUrl();
    coverDisplaySrc.value = URL.createObjectURL(base64Data);
    previewUrl.value = coverDisplaySrc.value;
    showCropperDialog.value = false;
  } catch (error) {
    console.error('处理封面失败:', error);
    ElMessage.error('处理封面失败，请重试');
  } finally {
    uploadLoading.value = false;
  }
};

const downloadTemplate = async () => {
  try {
    const blob = await request.get('/book/import/template', null, {
      responseType: 'blob',
      showDefaultMsg: false
    });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', 'book_import_template.csv');
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    window.URL.revokeObjectURL(url);
  } catch (error) {
    if (error?.code !== '401') {
      ElMessage.error(error?.message || '下载模板失败');
    }
  }
};

const handleImportFileChange = (file) => {
  importFile.value = file.raw;
};

const handleImportFileRemove = () => {
  importFile.value = null;
};

const submitImport = async () => {
  if (!importFile.value) {
    ElMessage.warning('请先选择CSV文件');
    return;
  }
  importLoading.value = true;
  importResult.value = null;
  try {
    const formData = new FormData();
    formData.append('file', importFile.value);
    const res = await request.post('/book/import', formData, {
      showDefaultMsg: false
    });
    importResult.value = res || null;
    ElMessage.success('导入完成');
  } catch (error) {
    console.error('导入失败:', error);
    ElMessage.error('导入失败，请检查文件格式');
  } finally {
    importLoading.value = false;
  }
};

const closeImportDialog = () => {
  importDialogVisible.value = false;
};

const handleImportDialogClosed = () => {
  importFile.value = null;
  importResult.value = null;
  if (importUploadRef.value) {
    importUploadRef.value.clearFiles();
  }
  fetchBooks();
};
</script>

<style lang="scss" scoped>
@use '@/assets/style/tokens' as *;
@use '@/assets/style/mixins' as *;

.book-management-container {
  padding: $space-lg;

  :deep(.el-table th.el-table__cell) {
    background-color: $color-bg-page;
    color: $color-text-secondary;
    font-weight: 600;
  }

  .page-header {
    margin-bottom: $space-lg;
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 18px $space-lg;
    @include section-title-bar;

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

    .header-actions {
      display: flex;
      align-items: center;
      flex-wrap: wrap;
      gap: $space-sm;

      .result-chip {
        padding: 8px 14px;
        border-radius: $radius-full;
        background: rgba($color-primary, 0.08);
        color: $color-primary;
        font-size: $text-sm;
        font-weight: 600;
      }

      :deep(.el-button) {
        min-height: 36px;
        border-radius: $radius-md;
        box-shadow: 0 8px 18px rgba($color-primary, 0.12);
      }
    }
  }

  .search-area {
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
    }
  }

  .table-area {
    @include card($radius-md);
    padding: $space-lg;
    overflow-x: auto;

    :deep(.el-table) {
      min-width: 1120px;
    }
  }

  .pagination-container {
    margin-top: $space-lg;
    display: flex;
    justify-content: center;
  }

  @media (max-width: 992px) {
    .page-header {
      flex-direction: column;
      align-items: stretch;
    }

    .header-actions {
      justify-content: flex-start;
      flex-wrap: wrap;
    }
  }

  .upload-container {
    display: flex;
    flex-direction: column;

    .cover-uploader {
      width: 140px;
      height: 196px;
      display: flex;
      justify-content: center;
      align-items: center;
      border: 1px dashed $color-text-tertiary;
      border-radius: $radius-sm;
      cursor: pointer;
      position: relative;
      overflow: hidden;
      transition: border-color $duration-normal;

      &:hover {
        border-color: $color-primary;
      }

      .cover-preview {
        width: 100%;
        height: 100%;
        object-fit: cover;
      }

      .upload-placeholder {
        display: flex;
        flex-direction: column;
        justify-content: center;
        align-items: center;
        color: $color-text-secondary;

        .upload-text {
          margin-top: $space-sm;
          font-size: $text-sm;
        }
      }
    }

    .change-cover-btn {
      margin-top: $space-sm;
      width: 140px;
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
          height: 140px;
          border: 1px solid $color-border;
          object-fit: cover;
        }
      }
    }
  }
}
</style>
