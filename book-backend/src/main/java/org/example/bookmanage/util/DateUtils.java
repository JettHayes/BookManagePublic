// Backend source file for DateUtils.
package org.example.bookmanage.util;

import java.time.LocalDate;

public class DateUtils {
    

    public static LocalDate getLastMonthFirstDay() {
        LocalDate today = LocalDate.now(); 
        int currentMonth = today.getMonthValue(); 
        int currentYear = today.getYear(); 

        
        if (currentMonth == 1) {
            return LocalDate.of(currentYear - 1, 12, 1);
        } else {
            
            return LocalDate.of(currentYear, currentMonth - 1, 1);
        }
    }
}
