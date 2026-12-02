package dev.propulsionteam.computed.graph;

import java.lang.annotation.ElementType;
import java.util.HashMap;
import java.util.Map;

import dev.propulsionteam.computed.Computed;
import net.neoforged.fml.ModList;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.objectweb.asm.Type;

public final class NodeTypes {
    private static final Map<Integer, NodeType> BY_ID = new HashMap<>();
    private static boolean loaded;

    private NodeTypes() {}

    public static synchronized void init() {
        if (loaded) {
            return;
        }
        ModFileScanData scan = ModList.get().getModFileById(Computed.MODID).getFile().getScanResult();
        Type annotation = Type.getType(RegisterNode.class);
        scan.getAnnotatedBy(RegisterNode.class, ElementType.TYPE).forEach(data -> {
            if (!annotation.equals(data.annotationType())) {
                return;
            }
            try {
                Class<?> clazz = Class.forName(data.clazz().getClassName());
                register((NodeType) clazz.getDeclaredConstructor().newInstance());
            } catch (ReflectiveOperationException | ClassCastException e) {
                throw new IllegalStateException("Cannot register node " + data.clazz().getClassName(), e);
            }
        });
        loaded = true;
        Computed.LOGGER.info("Registered {} node types", BY_ID.size());
    }

    private static void register(NodeType type) {
        NodeType previous = BY_ID.put(type.id(), type);
        if (previous != null) {
            throw new IllegalStateException(
                    "Duplicate node id 0x" + Integer.toHexString(type.id()) + ": " + previous + " and " + type);
        }
    }

    public static java.util.List<NodeType> all() {
        java.util.List<NodeType> list = new java.util.ArrayList<>(BY_ID.values());
        list.sort(java.util.Comparator.comparing(NodeType::category).thenComparing(NodeType::name));
        return list;
    }

    public static NodeType byName(String name) {
        for (NodeType type : BY_ID.values()) {
            if (type.name().equals(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("No node named " + name);
    }

    public static NodeType get(int id) {
        return BY_ID.get(id);
    }
}
