package com.example.ec.customer;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.ec.common.PasswordConfig;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class CustomerServiceTest {

    // 偽物のRepositoryを渡して、Serviceを自分で作る
    CustomerRepository customerRepository = mock(CustomerRepository.class);
    CustomerService customerService = new CustomerService(customerRepository, new PasswordConfig().passwordEncoder());

    @Test
    void 保存の直前に同じメールアドレスが登録されたら登録済みとして断る() {
        // ① 調べたときは、「まだ登録されていない(=false)」を返すように設定する
        when(customerRepository.existsByEmail("taro@example.com")).thenReturn(false);

        // ② 保存しようとすると、DBからエラーが返されるように設定する
        when(customerRepository.save(any()))
                .thenThrow(new DataIntegrityViolationException("customers_email_key"));

        CustomerCreateRequest request = new CustomerCreateRequest("taro@example.com", "password123", "山田太郎");

        assertThatThrownBy(() -> customerService.create(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void 重複以外の理由で保存できなければ登録済みとは伝えない() {
        // ① 調べたときは、「まだ登録されていない(=false)」を返すように設定する
        when(customerRepository.existsByEmail("taro@example.com")).thenReturn(false);

        // ② 保存しようとすると、DBからエラーが返されるように設定する
        when(customerRepository.save(any()))
                .thenThrow(new DataIntegrityViolationException("another_reason"));

        CustomerCreateRequest request = new CustomerCreateRequest("taro@example.com", "password123", "山田太郎");

        assertThatThrownBy(() -> customerService.create(request))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}