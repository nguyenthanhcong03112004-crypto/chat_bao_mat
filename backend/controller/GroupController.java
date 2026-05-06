package backend.controller;

import backend.model.Group;
import backend.repository.GroupRepository;
import java.sql.SQLException;
import java.util.List;

public class GroupController {
    private GroupRepository groupRepository;

    public GroupController() {
        this.groupRepository = new GroupRepository();
    }

    public boolean createGroup(String name, int creatorId, List<Integer> memberIds) {
        try {
            Group group = new Group();
            group.setName(name);
            group.setCreatorId(creatorId);
            
            if (groupRepository.save(group)) {
                groupRepository.addMember(group.getId(), creatorId);
                for (int mid : memberIds) {
                    groupRepository.addMember(group.getId(), mid);
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Group> getUserGroups(int userId) {
        try {
            return groupRepository.findByUser(userId);
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public List<Group> getAllGroups() {
        try {
            return groupRepository.findAll();
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        }
    }

    public boolean joinGroup(int groupId, int userId) {
        try {
            return groupRepository.addMember(groupId, userId);
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
