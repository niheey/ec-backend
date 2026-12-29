package com.example.ec.common;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.ec.product.ProductController;
import com.example.ec.product.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class) // Controllerとエラー処理だけを起動する
class GlobalExceptionHandlerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean // 本物の代わりに、偽物を入れる
    ProductService productService;

    @Test
    void 想定外のエラーは原因を見せずに500を返す() throws Exception {
        // 偽物に「findById(1) が呼ばれたら、例外を投げて」と教える
        when(productService.findById(1L))
                .thenThrow(new IllegalStateException("秘密の情報"));

        mockMvc.perform(get("/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("時間をおいて、もう一度お試しください"))
                .andExpect(content().string(not(containsString("秘密の情報"))));
    }
}