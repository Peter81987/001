<template>
  <ApplyBase :registID="registID" title="处置申请" :applyType="3" />
</template>

<script setup>
import ApplyBase from './ApplyBase.vue'
const props = defineProps({
  registID: { type: Number, default: null }
})
</script>
