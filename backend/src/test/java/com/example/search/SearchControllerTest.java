package com.example.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SearchController.class)
class SearchControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean MongoTemplate mongo;

    @ParameterizedTest
    @ValueSource(strings = {"category=TO", "page=-1", "page=1001", "size=0", "size=101", "size=abc"})
    void rejectsInvalidInput(String param) throws Exception {
        String[] p = param.split("=");
        mvc.perform(get("/api/products/search").param(p[0], p[1])).andExpect(status().isBadRequest());
        verifyNoInteractions(mongo);
    }

    @Test
    void buildsFilteredSortedPagedQuery() throws Exception {
        when(mongo.count(any(Query.class), eq(Product.class))).thenReturn(3L);
        when(mongo.find(any(Query.class), eq(Product.class))).thenReturn(List.of(
                new Product("FIX-003", "Alpha Driver", "alpha driver", "TOOLS", 9000, true)));

        mvc.perform(get("/api/products/search?q= ALPHA &category=TOOLS&page=1&size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].id").value("FIX-003"))
                .andExpect(jsonPath("$.items[0].active").doesNotExist());

        var captor = ArgumentCaptor.forClass(Query.class);
        verify(mongo).find(captor.capture(), eq(Product.class));
        Query query = captor.getValue();
        assertThat(query.getSkip()).isEqualTo(2);
        assertThat(query.getLimit()).isEqualTo(2);
        assertThat(query.getQueryObject().toString()).contains("active", "TOOLS", "alpha");
    }
}
