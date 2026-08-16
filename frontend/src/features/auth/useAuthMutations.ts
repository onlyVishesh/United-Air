import { useMutation } from '@tanstack/react-query';
import { api } from '../../services/api';
import { extractErrorMessage } from '../../services/apiClient';
import { useAuthStore } from '../../store/authStore';
import type { LoginRequest, RegisterRequest } from '../../types';

export function useLogin() {
  const login = useAuthStore((s) => s.login);
  return useMutation({
    mutationFn: (body: LoginRequest) => api.login(body),
    onSuccess: (res) => login(res),
  });
}

export function useRegister() {
  const login = useAuthStore((s) => s.login);
  return useMutation({
    mutationFn: (body: RegisterRequest) => api.register(body),
    onSuccess: (res) => login(res),
  });
}

export { extractErrorMessage };
