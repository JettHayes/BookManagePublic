// Backend source file for CsvImportResultDTO.
package org.example.bookmanage.DTO;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CsvImportResultDTO {
    private int successCount;
    private int failCount;
    private List<String> failDetails = new ArrayList<>();
}
