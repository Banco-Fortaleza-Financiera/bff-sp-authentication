package com.bancofortaleza.authentication.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.domain.Specification;

class SpecificationUtilsTest {

    @Test
    void equalIfNotNullReturnsConjunctionWhenValueIsNull() {
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Predicate conjunction = mock(Predicate.class);
        when(criteriaBuilder.conjunction()).thenReturn(conjunction);

        Predicate predicate = SpecificationUtils.equalIfNotNull("status", null)
                .toPredicate(mock(Root.class), mock(CriteriaQuery.class), criteriaBuilder);

        assertThat(predicate).isSameAs(conjunction);
        verify(criteriaBuilder).conjunction();
    }

    @Test
    void equalIfNotNullBuildsEqualPredicateForSimpleField() {
        Root<Object> root = mock(Root.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Path<Object> path = mock(Path.class);
        Predicate expectedPredicate = mock(Predicate.class);
        when(root.get("status")).thenReturn(path);
        when(criteriaBuilder.equal(path, "ACTIVE")).thenReturn(expectedPredicate);

        Predicate predicate = SpecificationUtils.equalIfNotNull("status", "ACTIVE")
                .toPredicate(root, mock(CriteriaQuery.class), criteriaBuilder);

        assertThat(predicate).isSameAs(expectedPredicate);
        verify(root).get("status");
        verify(criteriaBuilder).equal(path, "ACTIVE");
    }

    @Test
    void equalIfNotNullResolvesNestedFields() {
        Root<Object> root = mock(Root.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Path<Object> userPath = mock(Path.class);
        Path<Object> namePath = mock(Path.class);
        Predicate expectedPredicate = mock(Predicate.class);
        when(root.get("user")).thenReturn(userPath);
        when(userPath.get("name")).thenReturn(namePath);
        when(criteriaBuilder.equal(namePath, "Ana")).thenReturn(expectedPredicate);

        Predicate predicate = SpecificationUtils.equalIfNotNull("user.name", "Ana")
                .toPredicate(root, mock(CriteriaQuery.class), criteriaBuilder);

        assertThat(predicate).isSameAs(expectedPredicate);
        verify(criteriaBuilder).equal(namePath, "Ana");
    }

    @Test
    void containsIgnoreCaseReturnsConjunctionWhenSearchIsBlank() {
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Predicate conjunction = mock(Predicate.class);
        when(criteriaBuilder.conjunction()).thenReturn(conjunction);

        Predicate predicate = SpecificationUtils.containsIgnoreCase("  ", "name")
                .toPredicate(mock(Root.class), mock(CriteriaQuery.class), criteriaBuilder);

        assertThat(predicate).isSameAs(conjunction);
    }

    @Test
    void containsIgnoreCaseReturnsConjunctionWhenFieldsAreMissing() {
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Predicate conjunction = mock(Predicate.class);
        when(criteriaBuilder.conjunction()).thenReturn(conjunction);

        Specification<Object> specification = SpecificationUtils.containsIgnoreCase("ana");
        Predicate predicate = specification.toPredicate(mock(Root.class), mock(CriteriaQuery.class), criteriaBuilder);

        assertThat(predicate).isSameAs(conjunction);
    }

    @Test
    void containsIgnoreCaseBuildsLikePredicatesForEachField() {
        Root<Object> root = mock(Root.class);
        CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
        Path<Object> firstNamePath = mock(Path.class);
        Path<Object> lastNamePath = mock(Path.class);
        Expression<String> firstNameExpression = mock(Expression.class);
        Expression<String> lastNameExpression = mock(Expression.class);
        Predicate firstPredicate = mock(Predicate.class);
        Predicate secondPredicate = mock(Predicate.class);
        Predicate orPredicate = mock(Predicate.class);

        when(root.get("firstName")).thenReturn(firstNamePath);
        when(root.get("lastName")).thenReturn(lastNamePath);
        when(firstNamePath.as(String.class)).thenReturn(firstNameExpression);
        when(lastNamePath.as(String.class)).thenReturn(lastNameExpression);
        when(criteriaBuilder.lower(firstNameExpression)).thenReturn(firstNameExpression);
        when(criteriaBuilder.lower(lastNameExpression)).thenReturn(lastNameExpression);
        when(criteriaBuilder.like(firstNameExpression, "%ana%")).thenReturn(firstPredicate);
        when(criteriaBuilder.like(lastNameExpression, "%ana%")).thenReturn(secondPredicate);
        when(criteriaBuilder.or(any(Predicate[].class))).thenReturn(orPredicate);

        Predicate predicate = SpecificationUtils.containsIgnoreCase(" Ana ", "firstName", "lastName")
                .toPredicate(root, mock(CriteriaQuery.class), criteriaBuilder);

        assertThat(predicate).isSameAs(orPredicate);
        verify(criteriaBuilder).like(firstNameExpression, "%ana%");
        verify(criteriaBuilder).like(lastNameExpression, "%ana%");
        verify(criteriaBuilder).or(any(Predicate[].class));
    }
}
