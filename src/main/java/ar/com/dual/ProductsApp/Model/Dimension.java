package ar.com.dual.ProductsApp.Model;

import lombok.Data;

@Data
public class Dimension {
    private String length;
    private String width;
    private String height;

    public String getFormattedDimensions() {
        return String.format("%s x %s x %s",
                length != null ? length:"0",
                width != null ? width:"0",
                height != null ? height:"0");
    }
}
