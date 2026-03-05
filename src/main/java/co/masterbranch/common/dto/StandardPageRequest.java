package co.masterbranch.common.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@Data
@JsonPropertyOrder({
        "page_number",
        "page_size",
        "page_sort"
})
public abstract class StandardPageRequest {
    @JsonProperty("page_number")
    @Min(0)
    @Max(Integer.MAX_VALUE)
    private int pageNumber;
    @JsonProperty("page_size")
    @Min(1)
    @Max(1000)
    private int pageSize;
    @JsonProperty("page_sort")
    private Sort pageSort;

    public Sort getPageSort() {
        if (pageSort == null) return Sort.unsorted();
        return pageSort;
    }

    public Pageable getPageRequest() {
        return PageRequest.of(
                this.getPageNumber(),
                this.getPageSize(),
                this.getPageSort()
        );
    }
}
