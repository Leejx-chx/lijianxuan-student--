<template>
  <div v-loading="pageLoading" class="qualification">
    <div class="page-head">
      <el-button link :icon="ArrowLeft" @click="goBack">返回详情</el-button>
      <h2 class="title">资质上传与 AI 识别</h2>
      <span v-if="supplier" class="sub">{{ supplier.supplierName }}</span>
    </div>

    <el-row :gutter="16">
      <!-- 左：拖拽上传区 + 文件预览 -->
      <el-col :span="11">
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">上传资质文件</span></template>

          <el-upload
            drag
            :auto-upload="false"
            :show-file-list="false"
            accept=".jpg,.jpeg,.png,.pdf"
            :on-change="onFileChange"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="upload-text">将营业执照 / 资质证书拖到此处，或<em>点击上传</em></div>
            <template #tip>
              <div class="upload-tip">支持 jpg / png / pdf，单个文件不超过 10MB</div>
            </template>
          </el-upload>

          <!-- 上传后预览 -->
          <div v-if="fileName" class="preview">
            <div class="preview-bar">
              <el-icon><Document /></el-icon>
              <span class="preview-name">{{ fileName }}</span>
              <el-button link type="primary" @click="reset">重新上传</el-button>
            </div>
            <el-image v-if="previewUrl" :src="previewUrl" fit="contain" class="preview-img" :preview-src-list="[previewUrl]" />
          </div>
        </el-card>
      </el-col>

      <!-- 右：AI 识别结果 + 一致性校验 + 到期预警 + 人工审核 -->
      <el-col :span="13">
        <el-card shadow="never" class="block">
          <template #header><span class="block-title">AI 识别结果</span></template>

          <el-empty v-if="!result && !recognizing" description="上传文件后将自动识别" />
          <div v-loading="recognizing" element-loading-text="AI 正在识别...">
            <template v-if="result">
              <!-- 到期预警条（橙=即将到期 / 红=已过期），UI 规范 2.2 -->
              <el-alert
                v-if="result.warningStatus !== 'ok'"
                :title="result.warningMessage || ''"
                :type="result.warningStatus === 'expired' ? 'error' : result.warningStatus === 'manual_mode' ? 'info' : 'warning'"
                :closable="false"
                show-icon
                class="warn-bar"
              />

              <!-- 识别字段 -->
              <el-descriptions :column="1" border class="ocr-fields">
                <el-descriptions-item label="识别公司名称">
                  {{ result.companyName || '—' }}
                  <consistency-mark :state="result.matchSupplierName" />
                </el-descriptions-item>
                <el-descriptions-item label="统一社会信用代码">
                  {{ result.unifiedSocialCreditCode || '—' }}
                  <consistency-mark :state="result.matchCreditCode" />
                </el-descriptions-item>
                <el-descriptions-item label="有效期至">{{ result.expiryDate || '—' }}</el-descriptions-item>
                <el-descriptions-item label="识别置信度">
                  {{ result.confidence != null ? (result.confidence * 100).toFixed(0) + '%' : '—' }}
                </el-descriptions-item>
              </el-descriptions>

              <!-- 人工审核（通过 / 驳回）-->
              <div class="review">
                <span class="review-hint">
                  <el-tag v-if="result.manualReviewRequired" type="warning" effect="light" round>建议人工复核</el-tag>
                  <el-tag v-else type="success" effect="light" round>校验通过，可直接采纳</el-tag>
                </span>
                <div v-if="canAuditQualification" class="review-btns">
                  <el-button type="success" :disabled="reviewed" @click="onReview('pass')">审核通过</el-button>
                  <el-button type="danger" :disabled="reviewed" @click="onReview('reject')">驳回</el-button>
                </div>
              </div>
            </template>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, h, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, type UploadFile } from 'element-plus'
import { ArrowLeft, UploadFilled, Document } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { usePermissionSync } from '@/composables/usePermissionSync'
import { fetchSupplierById, type Supplier } from '@/api/supplierService'
import {
  recognizeQualification,
  getQualificationResult,
  auditQualification,
  type QualRecognizeResult
} from '@/api/qualificationService'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const pageLoading = ref(false)
const supplier = ref<Supplier>()

const fileName = ref('')
const previewUrl = ref('')
const recognizing = ref(false)
const result = ref<QualRecognizeResult>()
const reviewed = ref(false)
const canAuditQualification = computed(() => userStore.hasPermission('supplier:qualification:audit'))

usePermissionSync(['supplier:view'], '/supplier')

/** 一致性标记小组件：✓ 绿 / ✗ 红 / 灰（无法比对），就地用渲染函数实现，避免新建文件 */
const ConsistencyMark = (props: { state: boolean | null }) => {
  if (props.state === null || props.state === undefined) {
    return h('span', { style: 'color:#9CA3AF;margin-left:8px;font-size:13px' }, '（未关联供应商，无法比对）')
  }
  return props.state
    ? h('span', { style: 'color:#10B981;margin-left:8px;font-weight:600' }, '✓ 一致')
    : h('span', { style: 'color:#EF4444;margin-left:8px;font-weight:600' }, '✗ 不一致')
}

/** 选择/拖入文件后：生成预览并触发假 OCR */
async function onFileChange(uploadFile: UploadFile) {
  const raw = uploadFile.raw
  if (!raw) return
  fileName.value = raw.name
  reviewed.value = false
  result.value = undefined
  // 图片生成本地预览（pdf 不预览图）
  previewUrl.value = raw.type.startsWith('image/') ? URL.createObjectURL(raw) : ''

  recognizing.value = true
  try {
    const submitted = await recognizeQualification(String(route.params.id), raw, {
      supplierName: supplier.value?.supplierName,
      supplierCreditCode: supplier.value?.creditCode
    })
    // 真实后端为异步识别：上传仅返回占位（warningStatus=parsing），需拉取/轮询最终结果；
    // mock 模式上传时已直接返回完整结果（warningStatus 为 ok/expired 等），无需再拉。
    if (submitted.warningStatus === 'parsing' && submitted.qualificationId) {
      result.value = await pollQualificationResult(submitted.qualificationId)
    } else {
      result.value = submitted
    }
  } catch (e) {
    ElMessage.error((e as Error).message || '识别失败')
  } finally {
    recognizing.value = false
  }
}

/**
 * 拉取识别结果：先立即查一次（同步回落时已完成，立刻返回），
 * 仍在「解析中」则继续轮询，最多约 30 秒（15 次 × 2s）。
 */
async function pollQualificationResult(qualificationId: string): Promise<QualRecognizeResult> {
  const maxAttempts = 15
  const intervalMs = 2000
  let last: QualRecognizeResult | undefined
  for (let i = 0; i < maxAttempts; i++) {
    last = await getQualificationResult(qualificationId)
    if (last.qualificationStatus !== 'PARSING') {
      if (last.qualificationStatus === 'PARSE_FAILED') {
        ElMessage.error(last.warningMessage || '资质识别失败，请重新上传')
      }
      return last
    }
    await new Promise((r) => setTimeout(r, intervalMs))
  }
  ElMessage.warning('识别耗时较长，请稍后在资质列表查看结果')
  return last as QualRecognizeResult
}

async function onReview(action: 'pass' | 'reject') {
  try {
    await auditQualification(
      result.value?.qualificationId,
      action === 'pass',
      action === 'pass' ? '资料齐全，审核通过' : '资料不符，驳回'
    )
    reviewed.value = true
    if (action === 'pass') {
      ElMessage.success('已通过资质审核')
    } else {
      ElMessage.warning('已驳回该资质，请供应商重新提交')
    }
  } catch (e) {
    ElMessage.error((e as Error).message || '审核失败')
  }
}

function reset() {
  fileName.value = ''
  previewUrl.value = ''
  result.value = undefined
  reviewed.value = false
}

function goBack() {
  router.push(`/supplier/${route.params.id}`)
}

onMounted(async () => {
  pageLoading.value = true
  try {
    supplier.value = await fetchSupplierById(String(route.params.id))
  } finally {
    pageLoading.value = false
  }
})
</script>

<style scoped>
.qualification {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.page-head {
  display: flex;
  align-items: center;
  gap: 12px;
}
.title {
  margin: 0;
  font-size: 20px;
}
.sub {
  color: var(--scm-text-secondary);
  font-size: 14px;
}
.block-title {
  font-weight: 600;
}
.upload-icon {
  font-size: 46px;
  color: var(--scm-placeholder, #9ca3af);
  margin-bottom: 8px;
}
.upload-text {
  font-size: 14px;
  color: var(--scm-text-secondary);
}
.upload-text em {
  color: var(--scm-primary, #2563eb);
  font-style: normal;
}
.upload-tip {
  margin-top: 8px;
  font-size: 12px;
  color: var(--scm-placeholder, #9ca3af);
}
.preview {
  margin-top: 16px;
}
.preview-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--scm-text-secondary);
}
.preview-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.preview-img {
  width: 100%;
  max-height: 240px;
  margin-top: 10px;
  border: 1px solid var(--scm-border, #e2e8f0);
  border-radius: 8px;
}
.warn-bar {
  margin-bottom: 16px;
}
.ocr-fields {
  margin-bottom: 16px;
}
.review {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
</style>
