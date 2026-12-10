NEW_FILE_CODE
<template>
  <view class="preview-container">
    <web-view :src="pdfUrl"></web-view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'

const pdfUrl = ref('')

onMounted(() => {
  const pages = getCurrentPages()
  const currentPage = pages[pages.length - 1]
  const options = currentPage.options

  if (options.url) {
    pdfUrl.value = decodeURIComponent(options.url)
  }
})
</script>

<style scoped>
.preview-container {
  width: 100%;
  height: 100vh;
}
</style>
