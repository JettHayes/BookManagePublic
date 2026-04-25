// Backend source file for ListVO.
package org.example.bookmanage.VO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "通用列表视图对象")
public class ListVO<T> {

    @Schema(description = "列表内容")
    private List<T> items;

    public ListVO() {
    }

    public ListVO(List<T> items) {
        this.items = items;
    }
}
