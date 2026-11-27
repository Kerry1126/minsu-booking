<template>

  <div class="login-page">

    <div class="login-card">

      <h1>
        民宿预订系统
      </h1>

      <p class="subtitle">
        欢迎登录
      </p>


      <div class="form-item">

        <label>
          用户名
        </label>

        <input
          v-model="username"
          placeholder="请输入用户名"
        />

      </div>


      <div class="form-item">

        <label>
          密码
        </label>

        <input
          v-model="password"
          type="password"
          placeholder="请输入密码"
        />

      </div>


      <button @click="login">
        登录
      </button>


      <p v-if="message">
        {{ message }}
      </p>

    </div>

  </div>

</template>


<script setup>

import { ref } from 'vue'
import axios from 'axios'
import { useRouter } from 'vue-router'


const router = useRouter()


const username = ref('')
const password = ref('')
const message = ref('')


async function login(){

  try {

    const response =
      await axios.post(
        'http://localhost:8080/api/user/login',
        {
          username: username.value,
          password: password.value
        }
      )


    const data = response.data


    localStorage.setItem(
      'token',
      data.token
    )


    localStorage.setItem(
      'user',
      JSON.stringify(data)
    )


    message.value =
      '登录成功'


    router.push('/')


  } catch(error){

    message.value =
      error.response?.data || '登录失败'

  }

}

</script>
