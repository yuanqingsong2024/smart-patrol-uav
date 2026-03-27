<template>
  <span class="badge" :data-tone="tone">{{ text }}</span>
</template>

<script setup lang="ts">
import { computed } from "vue";

type Tone = "positive" | "warning" | "danger" | "neutral";

const props = defineProps<{ text: string; tone?: Tone }>();

const tone = computed(() => props.tone ?? "neutral");
</script>
