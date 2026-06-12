<template>
  <ApplyBase :registID="registID" title="检查申请" :applyType="1" />
</template>

<script setup>
import ApplyBase from './ApplyBase.vue'
const props = defineProps({
  registID: { type: Number, default: null }
})
</script>
