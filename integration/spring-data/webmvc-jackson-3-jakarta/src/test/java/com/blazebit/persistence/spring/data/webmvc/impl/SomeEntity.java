/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright Blazebit
 */

package com.blazebit.persistence.spring.data.webmvc.impl;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.util.Set;

@Entity
public class SomeEntity {
    @Id
    Long id;
    String name;
    @ManyToOne(fetch = FetchType.LAZY)
    SomeEntity parent;
    @OneToMany(mappedBy = "parent")
    Set<SomeEntity> children;
}
