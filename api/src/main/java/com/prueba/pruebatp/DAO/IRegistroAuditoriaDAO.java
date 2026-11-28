package com.prueba.pruebatp.DAO;

import com.prueba.pruebatp.domain.RegistroAuditoria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IRegistroAuditoriaDAO extends JpaRepository<RegistroAuditoria, Integer> {

    default void guardar(RegistroAuditoria registro) { save(registro); }
}
