<template>
  <ApplyBase :registID="registID" title="检验申请" :applyType="2" />
</template>

<script setup>
import ApplyBase from './ApplyBase.vue'
const props = defineProps({
  registID: { type: Number, default: null }
})
</script>
