<template>
  <TeacherDashboard v-if="role.isTeacher" />
  <StudentDetailsView v-else />
</template>

<script setup lang="ts">
import { useRoleStore } from '@/stores/role'
import TeacherDashboard from './TeacherDashboard.vue'
import StudentDetailsView from './StudentDetailsView.vue'

const role = useRoleStore()
</script>
