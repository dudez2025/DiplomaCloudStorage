<template>
    <main class="login">
        <h1 class="login__title">Облачное хранилище</h1>
        <p class="login__subtitle">
            Введите свою почту и пароль, чтобы начать работу в облачном хранилище
        </p>

        <form class="login__form" @submit.prevent>
            <e-input v-model="form.login"
                     :errors="formErrors.login"
                     placeholder="Введите вашу почту"
                     size="large"
                     @blur="validateForm('login')" />
            <e-input v-model="form.password"
                     :errors="formErrors.password"
                     placeholder="Введите ваш пароль"
                     size="large"
                     @blur="validateForm('password')" />

            <e-button :disabled="formHasLocalError"
                      class="form__submit"
                      size="large"
                      @click="submitForm">
                Войти
            </e-button>
        </form>
    </main>
</template>

<script lang="ts">
import { computed, defineComponent, reactive } from 'vue';
import EInput from '@/components/elements/EInput.vue';
import EButton from "@/components/elements/EButton.vue";
import { useStore } from "vuex";
import { useRouter } from 'vue-router';

export default defineComponent({
    name: 'LoginComponent',
    components: { EInput, EButton },
    setup() {
        const store = useStore();
        const router = useRouter();

        const form = reactive({
            login: '',
            password: ''
        });

        const formErrors = reactive({
            login: [] as string[],
            password: [] as string[]
        });

        const formHasLocalError = computed(() => {
            return (
                formErrors.login[0] === 'Необходимо ввести почту' ||
                formErrors.password[0] === 'Необходимо ввести пароль'
            );
        });

        const validateForm = (field: string | null = null) => {
            let errorHandled = false;

            if (!field || field === 'login') {
                if (form.login.length === 0) {
                    formErrors.login = ['Необходимо ввести почту'];
                    errorHandled = true;
                } else {
                    formErrors.login = [];
                }
            }

            if (!field || field === 'password') {
                if (form.password.length === 0) {
                    formErrors.password = ['Необходимо ввести пароль'];
                    errorHandled = true;
                } else {
                    formErrors.password = [];
                }
            }

            return !errorHandled;
        };

        const submitForm = () => {
            if (!validateForm()) return;

            store.dispatch('login', {
                login: form.login,
                password: form.password
            }).then(() => {
                formErrors.login = [];
                formErrors.password = [];
                router.push({ name: 'Home' });
            }).catch((res: any) => {
                if (res.data?.login?.length > 0) {
                    formErrors.login = res.data.login;
                }
                if (res.data?.password?.length > 0) {
                    formErrors.password = res.data.password;
                }
            });
        };

        return {
            form,
            formErrors,
            formHasLocalError,
            validateForm,
            submitForm
        };
    },
});
</script>

<style lang="scss" scoped>
.login {
    display: flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;

    &__title {
        margin-bottom: 58px;
        font-size: 64px;
        text-align: center;
    }

    &__subtitle {
        margin-bottom: 60px;
        max-width: 510px;
        font-size: 24px;
        font-weight: 300;
        text-align: center;
    }

    &__form {
        display: flex;
        flex-direction: column;
        align-items: center;
        width: 530px;

        .form__submit {
            margin-top: 60px;
            min-width: 175px;
        }
    }
}

.e-input + .e-input {
    margin-top: 26px;
}
</style>