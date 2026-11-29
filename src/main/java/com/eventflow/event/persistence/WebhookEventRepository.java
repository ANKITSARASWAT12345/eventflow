package com.eventflow.event.persistence;

import com.eventflow.event.domain.WebhookEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface WebhookEventRepository extends
        JpaRepository<WebhookEvent, UUID>,
        JpaSpecificationExecutor<WebhookEvent> {

}
