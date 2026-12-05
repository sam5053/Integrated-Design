// uni-app 应用入口：创建 Vue 应用实例并交给框架挂载。
import { createSSRApp } from "vue";
import App from "./App.vue";

export function createApp() {
  const app = createSSRApp(App);
  return {
    app,
  };
}
