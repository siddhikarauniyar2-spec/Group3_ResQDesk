package model;

import java.math.BigDecimal;

/** Aggregated completed goods distribution for one ward, item and unit. */
public class DistributedItem {
    private String ward;
    private String item;
    private String unit;
    private BigDecimal quantity;

    public DistributedItem() {}
    public DistributedItem(String ward,String item,String unit,BigDecimal quantity){
        this.ward=ward;this.item=item;this.unit=unit;this.quantity=quantity;
    }
    public String getWard(){return ward;}
    public void setWard(String ward){this.ward=ward;}
    public String getItem(){return item;}
    public void setItem(String item){this.item=item;}
    public String getUnit(){return unit;}
    public void setUnit(String unit){this.unit=unit;}
    public BigDecimal getQuantity(){return quantity;}
    public void setQuantity(BigDecimal quantity){this.quantity=quantity;}
}