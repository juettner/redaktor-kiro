package com.pdfredaction.model;

/**
 * Represents a rectangular area on a PDF page to be redacted
 * Validates: Requirements 4.1, 4.3
 */
public class RedactionArea {
    
    private int page;
    private float x;
    private float y;
    private float width;
    private float height;
    
    public RedactionArea() {
    }
    
    public RedactionArea(int page, float x, float y, float width, float height) {
        this.page = page;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }
    
    // Getters and Setters
    public int getPage() {
        return page;
    }
    
    public void setPage(int page) {
        this.page = page;
    }
    
    public float getX() {
        return x;
    }
    
    public void setX(float x) {
        this.x = x;
    }
    
    public float getY() {
        return y;
    }
    
    public void setY(float y) {
        this.y = y;
    }
    
    public float getWidth() {
        return width;
    }
    
    public void setWidth(float width) {
        this.width = width;
    }
    
    public float getHeight() {
        return height;
    }
    
    public void setHeight(float height) {
        this.height = height;
    }
}
