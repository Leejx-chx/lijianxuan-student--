<template>
  <div v-loading="loading" class="system-config">
    <div class="page-head">
      <div>
        <div class="crumb">设置 / 系统配置</div>
        <h1 class="title">系统关键配置</h1>
        <p class="desc">维护预警阈值、上传规则和 AI 降级开关，配置保存后对后续请求生效。</p>
      </div>
      <el-tag :type="form.aiManualModeEnabled ? 'warning' : 'success'" round effect="light">
        {{ form.aiManualModeEnabled ? '人工审核模式已开启' : 'AI 自动审核模式' }}
      </el-tag>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <template #header>
            <span class="block-title">基础参数</span>
          </template>

          <el-form ref="formRef" :model="form" :rules="rules" label-width="160px">
            <el-form-item label="预警阈值（天）" prop="warningDays">
              <el-input-number v-model="form.warningDays" :min="1" :max="365" />
            </el-form-item>

            <el-form-item label="资质允许上传格式" prop="qualificationUploadFormats">
              <el-select v-model="form.qualificationUploadFormats" multiple filterable allow-create default-first-option style="width: 100%">
                <el-option v-for="item in formatOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>

            <el-form-item label="合同允许上传格式" prop="contractUploadFormats">
              <el-select v-model="form.contractUploadFormats" multiple filterable allow-create default-first-option style="width: 100%">
                <el-option v-for="item in formatOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>

            <el-form-item label="文件大小限制（MB）" prop="maxUploadSizeMb">
              <el-input-number v-model="form.maxUploadSizeMb" :min="1" :max="100" />
            </el-form-item>

            <el-form-item label="AI 降级开关" prop="aiManualModeEnabled">
              <el-switch
                v-model="form.aiManualModeEnabled"
                inline-prompt
                active-text="人工"
                inactive-text="AI"
              />
              <div class="inline-tip">
                开启后，资质审核和合同审查将直接切换到人工处理流程。
              </div>
            </el-form-item>
          </el-form>

          <div class="actions">
            <el-button @click="load">重置</el-button>
            <el-button type="primary" :loading="saving" @click="onSave">保存配置</el-button>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="8">
        <el-card shadow="never" class="side-card">
          <template #header>
            <span class="block-title">生效说明</span>
          </template>
          <ul class="notes">
            <li>修改后对后续上传、识别和审查请求立即生效。</li>
            <li>开启人工审核模式后，AI 服务即使可用，也会优先走人工流程。</li>
            <li>每次保存都会写入操作日志，便于后续追溯配置变更。</li>
          </ul>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { fetchSystemConfig, updateSystemConfig, type SystemConfigPayload } from '@/api/systemConfigService'

const loading = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const formatOptions = ['jpg', 'jpeg', 'png', 'pdf', 'doc', 'docx']

const form = reactive<SystemConfigPayload>({
  warningDays: 30,
  qualificationUploadFormats: ['jpg', 'jpeg', 'png', 'pdf'],
  contractUploadFormats: ['pdf', 'doc', 'docx'],
  maxUploadSizeMb: 10,
  aiManualModeEnabled: false
})

const rules: FormRules<SystemConfigPayload> = {
  warningDays: [{ required: true, message: '请输入预警阈值', trigger: 'blur' }],
  qualificationUploadFormats: [{ required: true, message: '请至少保留一种资质上传格式', trigger: 'change' }],
  contractUploadFormats: [{ required: true, message: '请至少保留一种合同上传格式', trigger: 'change' }],
  maxUploadSizeMb: [{ required: true, message: '请输入文件大小限制', trigger: 'blur' }]
}

async function load() {
  loading.value = true
  try {
    const data = await fetchSystemConfig()
    form.warningDays = data.warningDays
    form.qualificationUploadFormats = [...data.qualificationUploadFormats]
    form.contractUploadFormats = [...data.contractUploadFormats]
    form.maxUploadSizeMb = data.maxUploadSizeMb
    form.aiManualModeEnabled = data.aiManualModeEnabled
  } catch (error) {
    ElMessage.error((error as Error).message || '读取系统配置失败')
  } finally {
    loading.value = false
  }
}

async function onSave() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const saved = await updateSystemConfig({
      warningDays: form.warningDays,
      qualificationUploadFormats: form.qualificationUploadFormats,
      contractUploadFormats: form.contractUploadFormats,
      maxUploadSizeMb: form.maxUploadSizeMb,
      aiManualModeEnabled: form.aiManualModeEnabled
    })
    form.warningDays = saved.warningDays
    form.qualificationUploadFormats = [...saved.qualificationUploadFormats]
    form.contractUploadFormats = [...saved.contractUploadFormats]
    form.maxUploadSizeMb = saved.maxUploadSizeMb
    form.aiManualModeEnabled = saved.aiManualModeEnabled
    ElMessage.success('系统配置已保存并生效')
  } catch (error) {
    ElMessage.error((error as Error).message || '保存系统配置失败')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.system-config {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.page-head {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  align-items: flex-start;
}

.crumb {
  font-size: 13px;
  color: var(--scm-text-secondary);
  margin-bottom: 8px;
}

.title {
  margin: 0 0 8px;
  font-size: 28px;
  color: var(--scm-text);
}

.desc {
  margin: 0;
  color: var(--scm-text-secondary);
  line-height: 1.7;
}

.block-title {
  font-size: 16px;
  font-weight: 600;
}

.inline-tip {
  margin-left: 12px;
  color: var(--scm-text-secondary);
  font-size: 13px;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.side-card {
  height: 100%;
}

.notes {
  margin: 0;
  padding-left: 18px;
  color: var(--scm-text-secondary);
  line-height: 1.9;
}

@media (max-width: 992px) {
  .page-head {
    flex-direction: column;
  }
}
</style>
