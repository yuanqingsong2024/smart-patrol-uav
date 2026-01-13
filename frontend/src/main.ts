import { createApp } from "vue";
import { createPinia } from "pinia";
import { createRouter, createWebHistory } from "vue-router";
import App from "./App.vue";
import { routes } from "./router";
import "./styles/main.css";

const app = createApp(App);

app.use(createPinia());
app.use(
  createRouter({
    history: createWebHistory(),
    routes
  })
);

app.mount("#app");
