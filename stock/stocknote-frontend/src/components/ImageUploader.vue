<template>
  <div class="image-uploader">
    <el-upload
      :http-request="customUpload"
      list-type="picture-card"
      v-model:file-list="fileList"
      :on-success="handleSuccess"
      :on-error="handleError"
      :on-preview="handlePreview"
      :before-upload="beforeUpload"
      :on-remove="handleRemove"
      :limit="limit"
      :on-exceed="handleExceed"
      accept="image/jpeg,image/png,image/webp"
    >
      <el-icon><Plus /></el-icon>
    </el-upload>
    <div class="upload-tip">最多 {{ limit }} 张，每张不超过 5MB，支持 jpg / png / webp</div>
    <el-dialog v-model="previewVisible" :title="previewTitle" width="fit-content" top="6vh" class="preview-dialog" append-to-body>
      <img :src="previewUrl" alt="预览" class="preview-img" />
    </el-dialog>
  </div>
</template>
<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { api } from '@/api'

const props = defineProps<{
  modelValue: number[]
  bizType: string
  bizId?: number | null
  limit?: number
  existingFiles?: any[]
}>()
const emit = defineEmits<{
  'update:modelValue': [value: number[]]
  'uploaded': [payload: { id: number; url: string }]
}>()

const limit = computed(() => props.limit ?? 9)
const fileList = ref<any[]>([])
const previewVisible = ref(false), previewUrl = ref(''), previewTitle = ref('')
const ids = ref<number[]>([...(props.modelValue || [])])
const uploaded = ref<Map<number, string>>(new Map())

watch(() => props.modelValue, (v) => {
  ids.value = [...(v || [])]
}, { deep: true })

watch(() => props.existingFiles, (files) => {
  if (!files || !files.length) return
  fileList.value = files.map((f: any) => {
    uploaded.value.set(f.id, f.url)
    return { name: f.fileName || '图片', url: f.url, uid: f.id, status: 'success' }
  })
  ids.value = files.map((f: any) => f.id)
  emit('update:modelValue', ids.value)
}, { immediate: true })

function beforeUpload(file: File) {
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    ElMessage.error('仅支持 jpg / png / webp')
    return false
  }
  return true
}

async function customUpload(options: any) {
  try {
    const res: any = await api.attachments.upload(options.file, props.bizType, props.bizId || 0)
    options.onSuccess(res)
  } catch (e) {
    options.onError(e)
  }
}

function handleSuccess(response: any, file: any, fileListArg: any[]) {
  if (response?.code !== 0 && response?.code !== 200) {
    ElMessage.error(response?.message || '上传失败')
    return
  }
  const data = response.data || response
  const id = Number(data.id)
  uploaded.value.set(id, data.url)
  ids.value = [...ids.value, id]
  emit('update:modelValue', ids.value)
  emit('uploaded', { id, url: data.url })
  const f = fileListArg.find((x: any) => x.uid === file.uid)
  if (f) { f.url = data.url; f.uid = id }
}

function handlePreview(file: any) {
  previewUrl.value = file.url || uploaded.value.get(Number(file.uid)) || ''
  previewTitle.value = file.name || '图片预览'
  previewVisible.value = true
}

function handleError() {
  ElMessage.error('上传失败，请检查网络或 OSS 配置')
}

function handleRemove(file: any) {
  const id = Number(file.uid || file.response?.data?.id)
  if (id) {
    ids.value = ids.value.filter(x => x !== id)
    emit('update:modelValue', ids.value)
    api.attachments.delete(id).catch(() => {})
  }
}

function handleExceed() {
  ElMessage.warning(`最多上传 ${limit.value} 张图片`)
}
</script>
<style scoped>
.upload-tip { font-size: 12px; color: #909399; margin-top: 6px; }
.preview-img {
  display: block;
  max-width: 88vw;
  max-height: 88vh;
  object-fit: contain;
}
:deep(.el-upload--picture-card) { width: 100px; height: 100px; line-height: 100px; }
:deep(.el-upload-list--picture-card .el-upload-list__item) { width: 100px; height: 100px; }
</style>

<style>
.preview-dialog.el-dialog { width: fit-content !important; max-width: 92vw; }
.preview-dialog .el-dialog__body { padding: 12px 16px 20px; }
</style>
