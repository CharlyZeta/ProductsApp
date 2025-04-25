package ar.com.dual.ProductsApp.Model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.ManyToMany;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class Dimension {
    private String length;
    private String width;
    private String height;

    @JsonIgnore
    public String getFormattedDimensions() {
        return String.format("%s x %s x %s",
                length != null ? length:"0",
                width != null ? width:"0",
                height != null ? height:"0");
    }
}
