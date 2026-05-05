package backend.controller;

import backend.repository.RoleRepository;
import java.util.List;

public class RoleController {
    private RoleRepository roleRepository;

    public RoleController() {
        this.roleRepository = new RoleRepository();
    }

    public List<Object[]> getAdminsWithRoles() {
        return roleRepository.getAdminsWithRoles();
    }

    public boolean updatePermissions(int roleId, String permissions) {
        return roleRepository.updatePermissions(roleId, permissions);
    }
}
