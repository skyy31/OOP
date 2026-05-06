package com.backend.demo.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChatResponse {
    private String answer;
    private String prompt;
    private List<ProductDto> matchedProducts;
}
