package com.retail.customershoppingapp.model;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class BannerResponse implements Serializable {

    @SerializedName("id")
    private Long id;

    @SerializedName("tag")
    private String tag;

    @SerializedName("title")
    private String title;

    @SerializedName("subtitle")
    private String subtitle;

    @SerializedName("buttonText")
    private String buttonText;

    @SerializedName("imageUrl")
    private String imageUrl;

    @SerializedName("bannerType")
    private String bannerType;

    @SerializedName("actionType")
    private String actionType;

    @SerializedName("actionValue")
    private String actionValue;

    @SerializedName("displayOrder")
    private Integer displayOrder;

    public BannerResponse() {}

    public BannerResponse(String tag, String title, String subtitle, String buttonText, String actionType) {
        this.tag = tag;
        this.title = title;
        this.subtitle = subtitle;
        this.buttonText = buttonText;
        this.actionType = actionType;
    }

    public Long getId() { return id; }
    public String getTag() { return tag; }
    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
    public String getButtonText() { return buttonText; }
    public String getImageUrl() { return imageUrl; }
    public String getBannerType() { return bannerType; }
    public String getActionType() { return actionType; }
    public String getActionValue() { return actionValue; }
    public Integer getDisplayOrder() { return displayOrder; }
}