package org.vti.dtn2504.mallservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.Where;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "products")
@Builder
@Where(clause = "is_deleted = false")
@SQLDelete(sql = "UPDATE products SET is_deleted = true, deleted_at = CURRENT_TIMESTAMP WHERE id = ?")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "sku")
    private String sku;
    @Column(name = "name")
    private String name;
    @Column(name = "slug")
    private String slug;
    @Column(name = "description",columnDefinition = "TEXT")
    private String description;
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    @Builder.Default
    private List<ProductImage> images = new ArrayList<>();
    @Column(name = "price", precision = 15, scale = 2)
    private BigDecimal price;
    @Column(name = "stock")
    private Integer stock;
    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";
    @Builder.Default
    private Boolean isDeleted = false;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // thêm ảnh
    public void addImage(ProductImage image) {
        if(images == null){
            this.images = new ArrayList<>();
        }
        image.setProduct(this);
        images.add(image);
    }

    // xoá ảnh
    public void removeImage(ProductImage image) {
        images.remove(image);
        image.setProduct(null);
    }
}
