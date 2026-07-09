<template>
  <div class="placeholder">
    <h2 class="page-title">{{ title }}</h2>
    <el-card class="ph-card" shadow="never">
      <el-empty :description="`「${title}」模块开发中`">
        <template #image>
          <el-icon class="ph-icon"><Tools /></el-icon>
        </template>
        <p class="ph-tip">
          本页为共用外壳下的占位页。<br />
          请由 <b>{{ owner }}</b> 按《前端UI设计规范说明》实现本模块，
          将本路由的组件替换为对应业务页面即可（外壳、菜单、配色已自动继承）。
        </p>
      </el-empty>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Tools } from '@element-plus/icons-vue'

const route = useRoute()
// 标题与负责人来自路由 meta（见 router/index.ts）
const title = computed(() => (route.meta.title as string) || '模块')
const owner = computed(() => (route.meta.owner as string) || '对应同学')
</script>

<style scoped>
.page-title {
  margin: 0 0 16px;
  font-size: 20px;
  font-weight: 600;
  color: var(--scm-text);
}
.ph-card {
  min-height: 60vh;
  display: flex;
  align-items: center;
  justify-content: center;
}
.ph-icon {
  font-size: 64px;
  color: var(--scm-placeholder);
}
.ph-tip {
  margin-top: 8px;
  color: var(--scm-text-secondary);
  font-size: 13px;
  line-height: 1.8;
  text-align: center;
}
</style>
