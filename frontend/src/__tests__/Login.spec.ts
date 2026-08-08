/**
 * @vitest-environment jsdom
 */
import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { createRouter, createWebHashHistory } from 'vue-router'
import Login from '@/views/Login.vue'

// Mock router
const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/login', name: 'Login', component: { template: '<div>Login</div>' } },
    { path: '/', name: 'Dashboard', component: { template: '<div>Dashboard</div>' } }
  ]
})

describe('Login.vue', () => {
  it('renders login form correctly', async () => {
    const wrapper = mount(Login, {
      global: {
        plugins: [router]
      }
    })

    // 检查登录表单元素存在
    expect(wrapper.find('form').exists()).toBe(true)
  })

  it('has username input', async () => {
    const wrapper = mount(Login, {
      global: {
        plugins: [router]
      }
    })

    // 检查用户名输入框
    const usernameInput = wrapper.find('input[type="text"], input[type="email"]')
    expect(usernameInput.exists()).toBe(true)
  })

  it('has password input', async () => {
    const wrapper = mount(Login, {
      global: {
        plugins: [router]
      }
    })

    // 检查密码输入框
    const passwordInput = wrapper.find('input[type="password"]')
    expect(passwordInput.exists()).toBe(true)
  })

  it('has submit button', async () => {
    const wrapper = mount(Login, {
      global: {
        plugins: [router]
      }
    })

    // 检查提交按钮
    const submitButton = wrapper.find('button[type="submit"]')
    expect(submitButton.exists()).toBe(true)
  })
})
