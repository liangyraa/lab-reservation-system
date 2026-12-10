<template>
  <router-view />
  <AiAssistant />
</template>

<script setup>
import AiAssistant from './components/AiAssistant.vue'
</script>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

body {
  font-family: 'Microsoft YaHei', Arial, sans-serif;
  background-color: #f5f7fa;
}
</style>
