// Backend source file for FileType.
package org.example.bookmanage.enumClass;

public enum FileType {
    
    TXT("text"),
    
    PDF("pdf"),
    
    IMG("img"),

    
    AUDIO("audio"),
    VIDEO("video"),
    COMMON("common");
    

    private final String typeName;

    FileType(String typeName) {
        this.typeName = typeName;
    }

    public String getTypeName() {
        return typeName;
    }
}