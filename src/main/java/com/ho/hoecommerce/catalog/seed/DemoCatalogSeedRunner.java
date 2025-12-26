package com.ho.hoecommerce.catalog.seed;

import com.ho.hoecommerce.catalog.entity.ProductEntity;
import com.ho.hoecommerce.catalog.model.ProductStatus;
import com.ho.hoecommerce.catalog.repo.ProductRepository;
import com.ho.hoecommerce.catalog.service.ProductTagsCodec;
import com.ho.hoecommerce.config.SeedProperties;
import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoCatalogSeedRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoCatalogSeedRunner.class);

    private final SeedProperties seedProperties;
    private final ProductRepository productRepository;

    public DemoCatalogSeedRunner(SeedProperties seedProperties, ProductRepository productRepository) {
        this.seedProperties = seedProperties;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedProperties.enabled()) {
            return;
        }

        seedProduct(
                "手表",
                new BigDecimal("1999.00"),
                100,
                "https://dummyimage.com/600x600/ededed/111111&text=Watch",
                List.of("智能", "穿戴"),
                "日常通勤与运动两相宜的智能手表。"
        );

        seedProduct(
                "手机",
                new BigDecimal("3999.00"),
                200,
                "https://dummyimage.com/600x600/ededed/111111&text=Phone",
                List.of("5G", "旗舰"),
                "大屏高刷与长续航，适合学习与娱乐。"
        );

        seedProduct(
                "电脑",
                new BigDecimal("5999.00"),
                50,
                "https://dummyimage.com/600x600/ededed/111111&text=Laptop",
                List.of("轻薄", "办公"),
                "轻薄便携的笔记本电脑，满足日常开发与办公。"
        );
    }

    private void seedProduct(
            String name,
            BigDecimal price,
            int stock,
            String imageUrl,
            List<String> tags,
            String description
    ) {
        productRepository.findByNameIgnoreCase(name).ifPresentOrElse(
                existing -> log.info("seed product exists: {} (id={})", existing.getName(), existing.getId()),
                () -> {
                    ProductEntity p = new ProductEntity();
                    p.setName(name);
                    p.setPrice(price);
                    p.setStock(stock);
                    p.setStatus(ProductStatus.ON_SALE);
                    p.setImageUrl(imageUrl);
                    p.setTagsJson(ProductTagsCodec.encode(tags));
                    p.setDescription(description);
                    productRepository.save(p);
                    log.info("seed product created: {}", name);
                }
        );
    }
}
