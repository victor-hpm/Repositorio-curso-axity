package com.axity.vehiclerental.service;

import com.axity.vehiclerental.dto.CustomerRequest;
import com.axity.vehiclerental.dto.CustomerResponse;
import com.axity.vehiclerental.dto.PageResponse;
import com.axity.vehiclerental.entity.Customer;
import com.axity.vehiclerental.exception.ResourceNotFoundException;
import com.axity.vehiclerental.repository.CustomerRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> list(String search, boolean includeInactive,
                                               Pageable pageable) {
        String term = blankToNull(search);
        Specification<Customer> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (!includeInactive) {
                predicates.add(criteriaBuilder.isTrue(root.get("active")));
            }
            if (term != null) {
                String pattern = "%" + term.toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(
                                criteriaBuilder.lower(root.get("fullName")), pattern),
                        criteriaBuilder.like(root.get("phone"), "%" + term + "%")));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return PageResponse.from(
                customerRepository.findAll(specification, pageable)
                        .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public CustomerResponse create(CustomerRequest request) {
        Customer customer = new Customer(
                request.fullName().trim(),
                request.address().trim(),
                request.birthDate(),
                request.phone().trim());
        return toResponse(customerRepository.save(customer));
    }

    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = findById(id);
        customer.update(
                request.fullName().trim(),
                request.address().trim(),
                request.birthDate(),
                request.phone().trim());
        return toResponse(customerRepository.save(customer));
    }

    // Borrado lógico: puede tener rentas históricas.
    public void delete(Long id) {
        Customer customer = findById(id);
        customer.deactivate();
        customerRepository.save(customer);
    }

    private Customer findById(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente", id));
    }

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFullName(),
                customer.getAddress(),
                customer.getBirthDate(),
                customer.getPhone(),
                customer.isActive(),
                customer.getCreatedAt(),
                customer.getUpdatedAt());
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
