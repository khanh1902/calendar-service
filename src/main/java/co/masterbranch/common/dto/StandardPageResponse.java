package co.masterbranch.common.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Data;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Data
@JsonPropertyOrder({
        "page_number",
        "page_size",
        "page_elements",
        "total_pages",
        "total_elements",
        "content",
})
public abstract class StandardPageResponse<T> {
    @JsonIgnore
    private Integer totalPages;
    @JsonIgnore
    private Long totalElements;
    @JsonIgnore
    private Integer numberOfElements;
    @JsonIgnore
    private Integer number;
    @JsonIgnore
    private Integer size;
    @JsonIgnore
    private Pageable pageable;

    @JsonProperty("total_pages")
    public Integer totalPages() {
        return totalPages;
    }

    @JsonProperty("total_elements")
    public Long totalElements() {
        return totalElements;
    }

    @JsonProperty("page_elements")
    public Integer numberOfElements() {
        return numberOfElements;
    }

    @JsonProperty("page_number")
    public Integer pageNumber() {
        return number;
    }

    @JsonProperty("page_size")
    public Integer pageSize() {
        return size;
    }

    private List<T> content;
}
