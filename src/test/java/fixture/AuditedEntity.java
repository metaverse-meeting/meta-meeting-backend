package fixture;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import com.sseomple.global.config.BaseTimeEntity;

/** 앱이 테이블을 찾지 않도록 com.sseomple 밖에 둔 테스트용 엔티티. */
@Entity
public class AuditedEntity extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
}
