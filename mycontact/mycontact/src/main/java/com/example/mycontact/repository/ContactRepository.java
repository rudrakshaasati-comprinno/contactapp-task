package com.example.mycontact.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.mycontact.entity.Contact;
import com.example.mycontact.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ContactRepository extends JpaRepository<Contact, Long> {

    List<Contact> findByUser(User user);
}
