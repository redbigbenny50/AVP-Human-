package com.human.common.gameplay.cosmetic;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Generated from the checked cosmetic models (export.py); re-export instead of editing by hand. {@link #BOXES} holds
 * each edition's cell boxes in cell-local pixels facing north, {@link #HIDDEN} the groups an edition does not show, and
 * {@link #CONTENTS} the swappable interior groups (first is the default). Split into small methods to stay under the
 * JVM's method size limit.
 */
public final class CosmeticModelTables {

    public static final Map<String, int[][]> BOXES;

    public static final Map<String, Set<String>> HIDDEN;

    public static final Map<String, List<String>> CONTENTS;

    /** Per design: its doors, lids and spinning parts. */
    public static final Map<String, List<CosmeticMotion>> MOTIONS;

    /** Per design: its dyeable fabric groups. */
    public static final Map<String, Set<String>> FABRIC;

    /** Per block (edition): its undyed fabric tint, RGB. */
    public static final Map<String, Integer> FABRIC_DEFAULT;

    /**
     * Per weapon-rack design: its gun mounts as {x, y, z, roll, scale, halfWidth, halfHeight} (model pixels / degrees).
     */
    public static final Map<String, float[][]> SLOTS;

    /** Per seating design: its seats as {x, surfaceY, z, turn} (model pixels / degrees from the piece's front). */
    public static final Map<String, float[][]> SEATS;

    /** Per shelf design: for each spot, the decoration groups hidden while that spot holds an item. */
    public static final Map<String, String[][]> SLOT_BONES;

    static {
        var boxes = new HashMap<String, int[][]>();
        var hidden = new HashMap<String, Set<String>>();
        var contents = new HashMap<String, List<String>>();
        var motions = new HashMap<String, List<CosmeticMotion>>();
        var fabric = new HashMap<String, Set<String>>();
        var fabricDefault = new HashMap<String, Integer>();
        var slots = new HashMap<String, float[][]>();
        var seats = new HashMap<String, float[][]>();
        var slotBones = new HashMap<String, String[][]>();
        boxes0(boxes);
        boxes1(boxes);
        boxes2(boxes);
        boxes3(boxes);
        boxes4(boxes);
        boxes5(boxes);
        boxes6(boxes);
        boxes7(boxes);
        boxes8(boxes);
        boxes9(boxes);
        boxes10(boxes);
        boxes11(boxes);
        boxes12(boxes);
        boxes13(boxes);
        boxes14(boxes);
        hidden0(hidden);
        hidden1(hidden);
        hidden2(hidden);
        hidden3(hidden);
        hidden4(hidden);
        hidden5(hidden);
        hidden6(hidden);
        hidden7(hidden);
        hidden8(hidden);
        hidden9(hidden);
        hidden10(hidden);
        hidden11(hidden);
        hidden12(hidden);
        hidden13(hidden);
        hidden14(hidden);
        contents0(contents);
        contents1(contents);
        motions0(motions);
        fabric0(fabric);
        fabricDefault0(fabricDefault);
        slotBones0(slotBones);
        seats0(seats);
        slots0(slots);
        BOXES = Collections.unmodifiableMap(boxes);
        HIDDEN = Collections.unmodifiableMap(hidden);
        CONTENTS = Collections.unmodifiableMap(contents);
        MOTIONS = Collections.unmodifiableMap(motions);
        FABRIC = Collections.unmodifiableMap(fabric);
        FABRIC_DEFAULT = Collections.unmodifiableMap(fabricDefault);
        SLOTS = Collections.unmodifiableMap(slots);
        SEATS = Collections.unmodifiableMap(seats);
        SLOT_BONES = Collections.unmodifiableMap(slotBones);
    }

    private CosmeticModelTables() {}

    private static void boxes0(Map<String, int[][]> map) {
        map.put("lab_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_lab_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_lab_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("lab_chair", new int[][] { { 2, 0, 2, 14, 13, 14 } });
        map.put("wy_lab_chair", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_lab_chair", new int[][] { { 1, 0, 2, 15, 16, 14 } });
        map.put("storage_cabinet", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_storage_cabinet", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_storage_cabinet", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("lab_terminal", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 1, 0, 1, 15, 9, 14 } });
        map.put("wy_lab_terminal", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 3, 0, 2, 15, 9, 14 } });
        map.put("uscm_lab_terminal", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 1, 0, 1, 15, 10, 14 } });
        map.put("equipment_cart", new int[][] { { 1, 0, 2, 15, 16, 14 } });
        map.put("wy_equipment_cart", new int[][] { { 1, 0, 1, 15, 16, 14 } });
        map.put("uscm_equipment_cart", new int[][] { { 1, 0, 2, 15, 16, 14 } });
        map.put("microscope", new int[][] { { 5, 0, 4, 11, 13, 12 } });
        map.put("wy_microscope", new int[][] { { 5, 0, 4, 11, 13, 12 } });
        map.put("uscm_microscope", new int[][] { { 5, 0, 4, 11, 13, 12 } });
        map.put("centrifuge", new int[][] { { 2, 0, 2, 14, 10, 14 } });
        map.put("wy_centrifuge", new int[][] { { 2, 0, 2, 14, 11, 14 } });
        map.put("uscm_centrifuge", new int[][] { { 2, 0, 2, 14, 10, 14 } });
        map.put("specimen_jar", new int[][] { { 3, 0, 3, 13, 16, 13 } });
        map.put("wy_specimen_jar", new int[][] { { 3, 0, 3, 13, 16, 13 } });
        map.put("uscm_specimen_jar", new int[][] { { 3, 0, 3, 13, 16, 13 } });
        map.put("sample_analyzer", new int[][] { { 2, 0, 2, 14, 8, 13 } });
        map.put("wy_sample_analyzer", new int[][] { { 2, 0, 2, 14, 10, 13 } });
        map.put("uscm_sample_analyzer", new int[][] { { 1, 0, 2, 15, 8, 13 } });
        map.put("sample_rack", new int[][] { { 2, 0, 5, 14, 9, 11 } });
        map.put("wy_sample_rack", new int[][] { { 2, 0, 5, 14, 9, 11 } });
        map.put("uscm_sample_rack", new int[][] { { 2, 0, 5, 14, 9, 11 } });
        map.put("exam_bed", new int[][] { { 0, 0, 2, 16, 13, 14 }, { 0, 0, 2, 16, 14, 14 } });
        map.put("wy_exam_bed", new int[][] { { 0, 0, 2, 16, 13, 14 }, { 0, 0, 2, 16, 14, 14 } });
        map.put("uscm_exam_bed", new int[][] { { 0, 0, 2, 16, 13, 14 }, { 0, 0, 2, 16, 14, 14 } });
        map.put("surgical_light", new int[][] { { 2, 4, 2, 16, 16, 14 }, { 0, 4, 2, 14, 16, 14 } });
        map.put("wy_surgical_light", new int[][] { { 2, 4, 1, 16, 16, 14 }, { 0, 4, 1, 14, 16, 14 } });
        map.put("uscm_surgical_light", new int[][] { { 2, 4, 2, 16, 16, 14 }, { 0, 4, 2, 14, 16, 14 } });
        map.put("privacy_screen", new int[][] { { 0, 0, 5, 16, 16, 11 }, { 0, 0, 5, 16, 16, 11 }, { 0, 0, 5, 16, 16, 11 } });
        map.put("wy_privacy_screen", new int[][] { { 0, 0, 5, 16, 16, 11 }, { 0, 0, 5, 16, 16, 11 }, { 0, 0, 5, 16, 16, 11 } });
        map.put("uscm_privacy_screen", new int[][] { { 0, 0, 5, 16, 16, 11 }, { 0, 0, 5, 16, 16, 11 }, { 0, 0, 5, 16, 16, 11 } });
        map.put("wall_cabinet", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_wall_cabinet", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_wall_cabinet", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("medical_station", new int[][] { { 2, 0, 3, 14, 16, 14 } });
        map.put("wy_medical_station", new int[][] { { 2, 0, 3, 14, 16, 14 } });
        map.put("uscm_medical_station", new int[][] { { 1, 0, 3, 14, 16, 14 } });
        map.put("cryo_support_unit", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_cryo_support_unit", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_cryo_support_unit", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put(
            "bunk_bed",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 12, 14 }, { 0, 0, 1, 16, 12, 14 } }
        );
        map.put(
            "wy_bunk_bed",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 12, 14 }, { 0, 0, 1, 16, 12, 14 } }
        );
        map.put(
            "uscm_bunk_bed",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 12, 14 }, { 0, 0, 1, 16, 12, 14 } }
        );
        map.put("dining_set", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("wy_dining_set", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("uscm_dining_set", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("habitat_locker", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("wy_habitat_locker", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("uscm_habitat_locker", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("sofa", new int[][] { { 0, 0, 2, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 } });
        map.put("wy_sofa", new int[][] { { 0, 0, 2, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 } });
        map.put("uscm_sofa", new int[][] { { 0, 0, 2, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 } });
    }

    private static void boxes1(Map<String, int[][]> map) {
        map.put("refrigerator", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("wy_refrigerator", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("uscm_refrigerator", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } });
        map.put(
            "control_desk",
            new int[][] {
                { 0, 4, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 3, 16, 8, 13 },
                { 4, 0, 8, 14, 8, 13 },
                { 0, 0, 8, 10, 8, 13 } }
        );
        map.put(
            "wy_control_desk",
            new int[][] {
                { 0, 4, 0, 16, 16, 15 },
                { 0, 0, 0, 16, 16, 15 },
                { 0, 0, 0, 16, 16, 15 },
                { 0, 0, 3, 16, 8, 13 },
                { 4, 0, 8, 14, 8, 13 },
                { 0, 0, 8, 10, 8, 13 } }
        );
        map.put(
            "uscm_control_desk",
            new int[][] {
                { 0, 4, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 3, 16, 8, 13 },
                { 4, 0, 8, 14, 8, 13 },
                { 0, 0, 8, 10, 8, 13 } }
        );
        map.put("office_chair", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_office_chair", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_office_chair", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        // The upper cells: the model reaches 12 px into the blocks above
        map.put(
            "shelving_unit",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 12, 15 }, { 0, 0, 1, 16, 12, 15 } }
        );
        map.put(
            "wy_shelving_unit",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 12, 15 }, { 0, 0, 1, 16, 12, 15 } }
        );
        map.put(
            "uscm_shelving_unit",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 12, 15 }, { 0, 0, 1, 16, 12, 15 } }
        );
        map.put("vending_machine", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_vending_machine", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("uscm_vending_machine", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("small_table", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_small_table", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_small_table", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("long_table", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_long_table", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_long_table", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put(
            "large_table",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_large_table",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_large_table",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("counter_unit", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_counter_unit", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_counter_unit", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("plain_desk", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_plain_desk", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_plain_desk", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("bare_lab_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_bare_lab_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_bare_lab_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("side_table", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_side_table", new int[][] { { 2, 0, 1, 14, 16, 14 } });
        map.put("uscm_side_table", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("junction_box", new int[][] { { 2, 0, 10, 14, 16, 16 } });
        map.put("wy_junction_box", new int[][] { { 2, 0, 10, 14, 16, 16 } });
        map.put("uscm_junction_box", new int[][] { { 2, 0, 10, 14, 16, 16 } });
        map.put("pipe_section", new int[][] { { 2, 0, 10, 13, 16, 16 } });
        map.put("wy_pipe_section", new int[][] { { 2, 0, 10, 13, 16, 16 } });
        map.put("uscm_pipe_section", new int[][] { { 2, 0, 10, 13, 16, 16 } });
        map.put("vent_panel", new int[][] { { 1, 1, 13, 15, 15, 16 } });
        map.put("wy_vent_panel", new int[][] { { 1, 1, 13, 15, 15, 16 } });
        map.put("uscm_vent_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("cable_tray", new int[][] { { 0, 2, 10, 16, 9, 16 } });
        map.put("wy_cable_tray", new int[][] { { 0, 2, 10, 16, 9, 16 } });
        map.put("uscm_cable_tray", new int[][] { { 0, 2, 10, 16, 9, 16 } });
        map.put("data_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("wy_data_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("uscm_data_panel", new int[][] { { 1, 1, 11, 15, 15, 16 } });
        map.put("conduit_section", new int[][] { { 0, 3, 11, 16, 13, 16 } });
        map.put("wy_conduit_section", new int[][] { { 0, 3, 11, 16, 13, 16 } });
        map.put("uscm_conduit_section", new int[][] { { 0, 3, 11, 16, 13, 16 } });
        map.put("ceiling_rail", new int[][] { { 0, 8, 5, 16, 16, 11 } });
        map.put("wy_ceiling_rail", new int[][] { { 0, 8, 5, 16, 16, 11 } });
        map.put("uscm_ceiling_rail", new int[][] { { 0, 6, 5, 16, 16, 11 } });
        map.put("armored_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("wy_armored_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("uscm_armored_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
    }

    private static void boxes2(Map<String, int[][]> map) {
        map.put("vent_fan", new int[][] { { 1, 1, 11, 15, 15, 16 } });
        map.put("wy_vent_fan", new int[][] { { 1, 1, 10, 15, 15, 16 } });
        map.put("uscm_vent_fan", new int[][] { { 1, 1, 10, 15, 15, 16 } });
        map.put("support_bracket", new int[][] { { 5, 4, 0, 11, 16, 16 } });
        map.put("wy_support_bracket", new int[][] { { 5, 4, 0, 11, 16, 16 } });
        map.put("uscm_support_bracket", new int[][] { { 5, 4, 0, 11, 16, 16 } });
        map.put("cable_panel", new int[][] { { 1, 0, 12, 15, 16, 16 } });
        map.put("wy_cable_panel", new int[][] { { 1, 0, 12, 15, 16, 16 } });
        map.put("uscm_cable_panel", new int[][] { { 1, 0, 12, 15, 16, 16 } });
        map.put("split_panel", new int[][] { { 1, 1, 12, 16, 15, 16 }, { 0, 1, 12, 15, 15, 16 } });
        map.put("wy_split_panel", new int[][] { { 1, 1, 12, 16, 15, 16 }, { 0, 1, 12, 15, 15, 16 } });
        map.put("uscm_split_panel", new int[][] { { 1, 1, 12, 16, 15, 16 }, { 0, 1, 12, 15, 15, 16 } });
        map.put("pipe_cluster", new int[][] { { 0, 2, 11, 16, 16, 16 }, { 0, 2, 11, 16, 16, 16 } });
        map.put("wy_pipe_cluster", new int[][] { { 0, 2, 11, 16, 16, 16 }, { 0, 2, 11, 16, 16, 16 } });
        map.put("uscm_pipe_cluster", new int[][] { { 0, 2, 11, 16, 16, 16 }, { 0, 2, 11, 16, 16, 16 } });
        map.put("cable_bundle", new int[][] { { 4, 1, 13, 12, 15, 16 } });
        map.put("wy_cable_bundle", new int[][] { { 4, 1, 13, 12, 15, 16 } });
        map.put("uscm_cable_bundle", new int[][] { { 4, 1, 13, 12, 15, 16 } });
        map.put("beam_section", new int[][] { { 0, 9, 5, 16, 16, 11 }, { 0, 9, 5, 16, 16, 11 } });
        map.put("wy_beam_section", new int[][] { { 0, 9, 4, 16, 16, 11 }, { 0, 9, 4, 16, 16, 11 } });
        map.put("uscm_beam_section", new int[][] { { 0, 9, 5, 16, 16, 11 }, { 0, 9, 5, 16, 16, 11 } });
        map.put("hanging_conduits", new int[][] { { 3, 4, 6, 16, 16, 10 }, { 0, 4, 6, 13, 16, 10 } });
        map.put("wy_hanging_conduits", new int[][] { { 3, 4, 6, 16, 16, 10 }, { 0, 4, 6, 13, 16, 10 } });
        map.put("uscm_hanging_conduits", new int[][] { { 3, 4, 6, 16, 16, 10 }, { 0, 4, 6, 13, 16, 10 } });
        map.put("junction_hub", new int[][] { { 0, 0, 10, 16, 16, 16 } });
        map.put("wy_junction_hub", new int[][] { { 0, 0, 10, 16, 16, 16 } });
        map.put("uscm_junction_hub", new int[][] { { 0, 0, 10, 16, 16, 16 } });
        map.put("filter_box", new int[][] { { 2, 2, 10, 14, 16, 16 } });
        map.put("wy_filter_box", new int[][] { { 2, 2, 10, 14, 16, 16 } });
        map.put("uscm_filter_box", new int[][] { { 2, 2, 10, 14, 16, 16 } });
        map.put("access_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("wy_access_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("uscm_access_panel", new int[][] { { 1, 1, 12, 15, 15, 16 } });
        map.put("stowage_rack", new int[][] { { 1, 1, 11, 15, 15, 16 } });
        map.put("wy_stowage_rack", new int[][] { { 1, 1, 11, 15, 15, 16 } });
        map.put("uscm_stowage_rack", new int[][] { { 1, 1, 11, 15, 15, 16 } });
        map.put("tool_mount", new int[][] { { 1, 2, 13, 15, 14, 16 } });
        map.put("wy_tool_mount", new int[][] { { 1, 2, 13, 15, 14, 16 } });
        map.put("uscm_tool_mount", new int[][] { { 1, 2, 12, 15, 14, 16 } });
        map.put("trash_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("wy_trash_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("uscm_trash_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("recycling_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("wy_recycling_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("uscm_recycling_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("biohazard_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("wy_biohazard_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("uscm_biohazard_bin", new int[][] { { 2, 0, 2, 14, 14, 14 } });
        map.put("janitor_cart", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_janitor_cart", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_janitor_cart", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("maintenance_kit", new int[][] { { 2, 0, 4, 14, 7, 12 } });
        map.put("wy_maintenance_kit", new int[][] { { 2, 0, 4, 14, 7, 12 } });
        map.put("uscm_maintenance_kit", new int[][] { { 2, 0, 4, 14, 7, 12 } });
        map.put("utility_cart", new int[][] { { 1, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("wy_utility_cart", new int[][] { { 1, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("uscm_utility_cart", new int[][] { { 1, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("work_light", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_work_light", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_work_light", new int[][] { { 2, 0, 2, 14, 16, 14 } });
    }

    private static void boxes3(Map<String, int[][]> map) {
        map.put("stove", new int[][] { { 1, 0, 0, 15, 15, 15 } });
        map.put("wy_stove", new int[][] { { 1, 0, 0, 15, 15, 15 } });
        map.put("uscm_stove", new int[][] { { 0, 0, 0, 16, 15, 15 } });
        map.put("sink_unit", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_sink_unit", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_sink_unit", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("toilet", new int[][] { { 2, 0, 2, 14, 16, 16 } });
        map.put("wy_toilet", new int[][] { { 2, 0, 2, 14, 16, 16 } });
        map.put("uscm_toilet", new int[][] { { 2, 0, 2, 14, 16, 16 } });
        map.put("shower", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_shower", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_shower", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("food_dispenser", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_food_dispenser", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_food_dispenser", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("coffee_machine", new int[][] { { 2, 0, 3, 14, 16, 14 } });
        map.put("wy_coffee_machine", new int[][] { { 2, 0, 3, 14, 16, 14 } });
        map.put("uscm_coffee_machine", new int[][] { { 2, 0, 3, 14, 16, 14 } });
        map.put("water_cooler", new int[][] { { 3, 0, 2, 13, 16, 13 } });
        map.put("wy_water_cooler", new int[][] { { 3, 0, 2, 13, 16, 13 } });
        map.put("uscm_water_cooler", new int[][] { { 2, 0, 2, 14, 16, 13 } });
        map.put("microwave", new int[][] { { 1, 0, 1, 15, 8, 14 } });
        map.put("wy_microwave", new int[][] { { 1, 0, 1, 15, 8, 14 } });
        map.put("uscm_microwave", new int[][] { { 1, 0, 1, 15, 8, 14 } });
        map.put("water_dispenser", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 3, 14, 15, 14 } });
        map.put("wy_water_dispenser", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 15, 14 } });
        map.put("uscm_water_dispenser", new int[][] { { 1, 0, 1, 15, 16, 14 }, { 1, 0, 3, 15, 15, 14 } });
        map.put("heater_unit", new int[][] { { 1, 0, 3, 15, 12, 14 } });
        map.put("wy_heater_unit", new int[][] { { 1, 0, 3, 15, 12, 14 } });
        map.put("uscm_heater_unit", new int[][] { { 1, 0, 3, 15, 12, 14 } });
        map.put("ration_warmer", new int[][] { { 1, 0, 1, 15, 10, 14 } });
        map.put("wy_ration_warmer", new int[][] { { 1, 0, 1, 15, 10, 14 } });
        map.put("uscm_ration_warmer", new int[][] { { 1, 0, 1, 15, 10, 14 } });
        map.put("cargo_crate", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_cargo_crate", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_cargo_crate", new int[][] { { 0, 0, 0, 16, 16, 16 } });
        map.put("pallet", new int[][] { { 0, 0, 0, 16, 10, 16 } });
        map.put("wy_pallet", new int[][] { { 0, 0, 0, 16, 11, 16 } });
        map.put("uscm_pallet", new int[][] { { 0, 0, 0, 16, 9, 16 } });
        map.put("maintenance_workbench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_maintenance_workbench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_maintenance_workbench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("tool_chest", new int[][] { { 1, 0, 2, 16, 16, 14 } });
        map.put("wy_tool_chest", new int[][] { { 1, 0, 2, 16, 16, 14 } });
        map.put("uscm_tool_chest", new int[][] { { 1, 0, 2, 16, 16, 14 } });
        map.put("security_desk", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("wy_security_desk", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("uscm_security_desk", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } });
        map.put("checkpoint_scanner", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_checkpoint_scanner", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_checkpoint_scanner", new int[][] { { 1, 0, 2, 15, 16, 14 } });
        map.put("tool_cart", new int[][] { { 0, 0, 1, 15, 16, 15 } });
        map.put("wy_tool_cart", new int[][] { { 0, 0, 1, 15, 16, 15 } });
        map.put("uscm_tool_cart", new int[][] { { 0, 0, 1, 15, 16, 15 } });
        map.put("ammo_rack", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_ammo_rack", new int[][] { { 0, 0, 0, 16, 16, 15 } });
        map.put("uscm_ammo_rack", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("armory_locker", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_armory_locker", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } });
        map.put("uscm_armory_locker", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
    }

    private static void boxes4(Map<String, int[][]> map) {
        map.put("security_checkpoint", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_security_checkpoint", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_security_checkpoint", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put(
            "security_gate",
            new int[][] {
                { 0, 0, 4, 4, 16, 12 },
                { 12, 0, 4, 16, 16, 12 },
                { 0, 0, 4, 4, 16, 12 },
                { 12, 0, 4, 16, 16, 12 },
                { 0, 0, 4, 16, 16, 12 },
                { 0, 0, 4, 16, 16, 12 } }
        );
        map.put(
            "wy_security_gate",
            new int[][] {
                { 0, 0, 3, 4, 16, 12 },
                { 12, 0, 3, 16, 16, 12 },
                { 0, 0, 3, 4, 16, 12 },
                { 12, 0, 3, 16, 16, 12 },
                { 0, 0, 3, 16, 16, 12 },
                { 0, 0, 3, 16, 16, 12 } }
        );
        map.put(
            "uscm_security_gate",
            new int[][] {
                { 0, 0, 3, 4, 16, 13 },
                { 12, 0, 3, 16, 16, 13 },
                { 0, 0, 4, 4, 16, 12 },
                { 12, 0, 4, 16, 16, 12 },
                { 0, 0, 4, 16, 16, 12 },
                { 0, 0, 4, 16, 16, 12 } }
        );
        map.put("turnstile", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_turnstile", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_turnstile", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("field_supply_case", new int[][] { { 1, 0, 0, 15, 9, 16 }, { 1, 0, 0, 15, 9, 16 } });
        map.put("wy_field_supply_case", new int[][] { { 1, 0, 0, 15, 9, 16 }, { 1, 0, 0, 15, 9, 16 } });
        map.put("uscm_field_supply_case", new int[][] { { 1, 0, 0, 15, 10, 16 }, { 1, 0, 0, 15, 10, 16 } });
        map.put("hydro_tray", new int[][] { { 1, 0, 2, 15, 16, 14 } });
        map.put("wy_hydro_tray", new int[][] { { 1, 0, 2, 15, 16, 14 } });
        map.put("uscm_hydro_tray", new int[][] { { 0, 0, 2, 16, 16, 14 } });
        map.put("grow_rack", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_grow_rack", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_grow_rack", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("arcade_machine", new int[][] { { 1, 0, 3, 15, 16, 15 }, { 1, 0, 4, 15, 16, 15 } });
        map.put("wy_arcade_machine", new int[][] { { 1, 0, 3, 15, 16, 15 }, { 1, 0, 4, 15, 16, 15 } });
        map.put("uscm_arcade_machine", new int[][] { { 1, 0, 3, 15, 16, 15 }, { 1, 0, 4, 15, 16, 15 } });
        map.put("exercise_bench", new int[][] { { 2, 0, 3, 16, 9, 13 }, { 0, 0, 2, 12, 16, 14 } });
        map.put("wy_exercise_bench", new int[][] { { 2, 0, 3, 16, 9, 13 }, { 0, 0, 2, 12, 16, 14 } });
        map.put("uscm_exercise_bench", new int[][] { { 2, 0, 3, 16, 9, 13 }, { 0, 0, 2, 12, 16, 14 } });
        map.put("hydroponic_unit", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_hydroponic_unit", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_hydroponic_unit", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("plant_cabinet", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("wy_plant_cabinet", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("uscm_plant_cabinet", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("entertainment_console", new int[][] { { 0, 0, 2, 16, 16, 14 } });
        map.put("wy_entertainment_console", new int[][] { { 0, 0, 2, 16, 16, 14 } });
        map.put("uscm_entertainment_console", new int[][] { { 0, 0, 2, 16, 16, 14 } });
        map.put("armor_stand", new int[][] { { 2, 0, 4, 14, 16, 12 }, { 2, 0, 6, 14, 14, 10 } });
        map.put("wy_armor_stand", new int[][] { { 2, 0, 4, 14, 16, 12 }, { 2, 0, 5, 14, 14, 10 } });
        map.put("uscm_armor_stand", new int[][] { { 2, 0, 4, 14, 16, 12 }, { 2, 0, 6, 14, 14, 10 } });
        map.put("botanical_table", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_botanical_table", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_botanical_table", new int[][] { { 0, 0, 1, 16, 16, 15 } });
        map.put("recreation_table", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("wy_recreation_table", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("uscm_recreation_table", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("desktop_terminal", new int[][] { { 4, 0, 2, 12, 7, 13 } });
        map.put("wy_desktop_terminal", new int[][] { { 4, 0, 2, 13, 7, 13 } });
        map.put("uscm_desktop_terminal", new int[][] { { 4, 0, 2, 12, 7, 13 } });
        map.put("keyboard", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("wy_keyboard", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("uscm_keyboard", new int[][] { { 2, 0, 4, 14, 2, 11 } });
        map.put("paperwork_stack", new int[][] { { 4, 0, 5, 12, 4, 12 } });
        map.put("wy_paperwork_stack", new int[][] { { 4, 0, 5, 12, 4, 12 } });
        map.put("uscm_paperwork_stack", new int[][] { { 4, 0, 5, 12, 4, 12 } });
        map.put("clipboard", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("wy_clipboard", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("uscm_clipboard", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("book_stack", new int[][] { { 4, 0, 5, 12, 7, 11 } });
        map.put("wy_book_stack", new int[][] { { 4, 0, 5, 12, 7, 11 } });
        map.put("uscm_book_stack", new int[][] { { 4, 0, 5, 12, 7, 11 } });
        map.put("coffee_mug", new int[][] { { 6, 0, 6, 11, 5, 10 } });
        map.put("wy_coffee_mug", new int[][] { { 6, 0, 6, 11, 5, 10 } });
        map.put("uscm_coffee_mug", new int[][] { { 6, 0, 6, 11, 5, 10 } });
    }

    private static void boxes5(Map<String, int[][]> map) {
        map.put("food_tray", new int[][] { { 3, 0, 4, 13, 4, 12 } });
        map.put("wy_food_tray", new int[][] { { 3, 0, 4, 13, 4, 12 } });
        map.put("uscm_food_tray", new int[][] { { 3, 0, 4, 13, 4, 12 } });
        map.put("tool_tray", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("wy_tool_tray", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("uscm_tool_tray", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("bottles", new int[][] { { 4, 0, 6, 10, 8, 9 } });
        map.put("wy_bottles", new int[][] { { 4, 0, 6, 10, 8, 9 } });
        map.put("uscm_bottles", new int[][] { { 4, 0, 6, 10, 8, 9 } });
        map.put("test_tubes", new int[][] { { 4, 0, 6, 12, 7, 9 } });
        map.put("wy_test_tubes", new int[][] { { 4, 0, 6, 12, 7, 9 } });
        map.put("uscm_test_tubes", new int[][] { { 4, 0, 6, 12, 7, 9 } });
        map.put("sample_case", new int[][] { { 3, 0, 4, 13, 5, 11 } });
        map.put("wy_sample_case", new int[][] { { 3, 0, 4, 13, 5, 11 } });
        map.put("uscm_sample_case", new int[][] { { 3, 0, 4, 13, 5, 11 } });
        map.put("first_aid_kit", new int[][] { { 4, 0, 4, 12, 6, 11 } });
        map.put("wy_first_aid_kit", new int[][] { { 4, 0, 4, 12, 6, 11 } });
        map.put("uscm_first_aid_kit", new int[][] { { 4, 0, 4, 12, 6, 11 } });
        map.put("fire_extinguisher", new int[][] { { 6, 0, 5, 11, 13, 10 } });
        map.put("wy_fire_extinguisher", new int[][] { { 6, 0, 5, 11, 13, 10 } });
        map.put("uscm_fire_extinguisher", new int[][] { { 5, 0, 5, 11, 13, 11 } });
        map.put("spare_hard_hat", new int[][] { { 4, 0, 4, 12, 5, 12 } });
        map.put("wy_spare_hard_hat", new int[][] { { 4, 0, 4, 12, 5, 12 } });
        map.put("uscm_spare_hard_hat", new int[][] { { 4, 0, 4, 12, 5, 12 } });
        map.put("boot_pair", new int[][] { { 4, 0, 4, 10, 8, 11 } });
        map.put("wy_boot_pair", new int[][] { { 4, 0, 4, 10, 8, 11 } });
        map.put("uscm_boot_pair", new int[][] { { 4, 0, 4, 10, 8, 11 } });
        map.put("duffel_bag", new int[][] { { 1, 0, 5, 15, 7, 11 } });
        map.put("wy_duffel_bag", new int[][] { { 1, 0, 5, 15, 7, 11 } });
        map.put("uscm_duffel_bag", new int[][] { { 1, 0, 5, 15, 7, 11 } });
        map.put("toolbox", new int[][] { { 3, 0, 5, 13, 7, 11 } });
        map.put("wy_toolbox", new int[][] { { 3, 0, 5, 13, 7, 11 } });
        map.put("uscm_toolbox", new int[][] { { 3, 0, 5, 13, 7, 11 } });
        map.put("tape_roll", new int[][] { { 5, 0, 6, 13, 2, 10 } });
        map.put("wy_tape_roll", new int[][] { { 5, 0, 6, 13, 2, 10 } });
        map.put("uscm_tape_roll", new int[][] { { 5, 0, 6, 13, 2, 10 } });
        map.put("facility_sign", new int[][] { { 2, 4, 14, 14, 12, 16 } });
        map.put("wy_facility_sign", new int[][] { { 2, 4, 14, 14, 12, 16 } });
        map.put("uscm_facility_sign", new int[][] { { 2, 4, 14, 14, 12, 16 } });
        map.put("handheld_device", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("wy_handheld_device", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("uscm_handheld_device", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("comms_radio", new int[][] { { 3, 0, 5, 13, 14, 11 } });
        map.put("wy_comms_radio", new int[][] { { 3, 0, 5, 13, 14, 11 } });
        map.put("uscm_comms_radio", new int[][] { { 3, 0, 5, 13, 14, 11 } });
        map.put("file_stack", new int[][] { { 4, 0, 4, 12, 5, 12 } });
        map.put("wy_file_stack", new int[][] { { 4, 0, 4, 12, 5, 12 } });
        map.put("uscm_file_stack", new int[][] { { 4, 0, 4, 12, 5, 12 } });
        map.put("alarm_siren", new int[][] { { 5, 6, 10, 11, 12, 16 } });
        map.put("wy_alarm_siren", new int[][] { { 5, 6, 10, 11, 12, 16 } });
        map.put("uscm_alarm_siren", new int[][] { { 5, 6, 10, 11, 12, 16 } });
        map.put("intercom", new int[][] { { 5, 4, 13, 11, 12, 16 } });
        map.put("wy_intercom", new int[][] { { 5, 4, 13, 11, 12, 16 } });
        map.put("uscm_intercom", new int[][] { { 5, 4, 13, 11, 12, 16 } });
        map.put("wall_speaker", new int[][] { { 4, 5, 12, 12, 13, 16 } });
        map.put("wy_wall_speaker", new int[][] { { 4, 5, 12, 12, 13, 16 } });
        map.put("uscm_wall_speaker", new int[][] { { 4, 5, 12, 12, 13, 16 } });
        map.put("security_camera", new int[][] { { 6, 9, 4, 10, 14, 16 } });
        map.put("wy_security_camera", new int[][] { { 6, 9, 4, 10, 14, 16 } });
        map.put("uscm_security_camera", new int[][] { { 6, 9, 4, 10, 14, 16 } });
    }

    private static void boxes6(Map<String, int[][]> map) {
        map.put("wall_clock", new int[][] { { 3, 3, 12, 13, 13, 16 } });
        map.put("wy_wall_clock", new int[][] { { 3, 3, 12, 13, 13, 16 } });
        map.put("uscm_wall_clock", new int[][] { { 3, 3, 12, 13, 13, 16 } });
        map.put("warning_sign", new int[][] { { 3, 3, 15, 13, 13, 16 } });
        map.put("wy_warning_sign", new int[][] { { 3, 3, 15, 13, 13, 16 } });
        map.put("uscm_warning_sign", new int[][] { { 3, 3, 15, 13, 13, 16 } });
        map.put("map_panel", new int[][] { { 1, 2, 14, 15, 14, 16 } });
        map.put("wy_map_panel", new int[][] { { 1, 2, 14, 15, 14, 16 } });
        map.put("uscm_map_panel", new int[][] { { 1, 2, 14, 15, 14, 16 } });
        map.put("electrical_box", new int[][] { { 4, 0, 11, 12, 12, 16 } });
        map.put("wy_electrical_box", new int[][] { { 4, 0, 11, 12, 12, 16 } });
        map.put("uscm_electrical_box", new int[][] { { 4, 0, 11, 12, 12, 16 } });
        map.put("switch_panel", new int[][] { { 4, 4, 14, 12, 12, 16 } });
        map.put("wy_switch_panel", new int[][] { { 4, 4, 14, 12, 12, 16 } });
        map.put("uscm_switch_panel", new int[][] { { 4, 4, 14, 12, 12, 16 } });
        map.put("keypad", new int[][] { { 5, 5, 13, 11, 12, 16 } });
        map.put("wy_keypad", new int[][] { { 5, 5, 13, 11, 12, 16 } });
        map.put("uscm_keypad", new int[][] { { 5, 5, 13, 11, 12, 16 } });
        map.put("wall_handset", new int[][] { { 6, 2, 13, 11, 12, 16 } });
        map.put("wy_wall_handset", new int[][] { { 6, 2, 13, 11, 12, 16 } });
        map.put("uscm_wall_handset", new int[][] { { 6, 2, 13, 11, 12, 16 } });
        map.put("screen_panel", new int[][] { { 3, 4, 13, 13, 12, 16 } });
        map.put("wy_screen_panel", new int[][] { { 3, 4, 13, 13, 12, 16 } });
        map.put("uscm_screen_panel", new int[][] { { 3, 4, 13, 13, 12, 16 } });
        map.put("screen_board", new int[][] { { 1, 2, 13, 15, 14, 16 } });
        map.put("wy_screen_board", new int[][] { { 1, 2, 13, 15, 14, 16 } });
        map.put("uscm_screen_board", new int[][] { { 1, 2, 13, 15, 14, 16 } });
        map.put("pipe_mount", new int[][] { { 5, 0, 11, 11, 16, 16 } });
        map.put("wy_pipe_mount", new int[][] { { 5, 0, 11, 11, 16, 16 } });
        map.put("uscm_pipe_mount", new int[][] { { 5, 0, 11, 11, 16, 16 } });
        map.put("cable_hook", new int[][] { { 6, 5, 12, 10, 13, 16 } });
        map.put("wy_cable_hook", new int[][] { { 6, 5, 12, 10, 13, 16 } });
        map.put("uscm_cable_hook", new int[][] { { 6, 5, 12, 10, 13, 16 } });
        map.put("tool_rack", new int[][] { { 1, 3, 13, 15, 12, 16 } });
        map.put("wy_tool_rack", new int[][] { { 1, 3, 13, 15, 12, 16 } });
        map.put("uscm_tool_rack", new int[][] { { 1, 3, 13, 15, 12, 16 } });
        map.put("coat_hook", new int[][] { { 5, 2, 13, 11, 13, 16 } });
        map.put("wy_coat_hook", new int[][] { { 5, 2, 13, 11, 13, 16 } });
        map.put("uscm_coat_hook", new int[][] { { 5, 2, 13, 11, 13, 16 } });
        map.put("wall_shelf", new int[][] { { 1, 4, 10, 15, 13, 16 } });
        map.put("wy_wall_shelf", new int[][] { { 1, 4, 10, 15, 13, 16 } });
        map.put("uscm_wall_shelf", new int[][] { { 1, 4, 10, 15, 13, 16 } });
        map.put("petri_dishes", new int[][] { { 5, 0, 5, 11, 4, 11 } });
        map.put("wy_petri_dishes", new int[][] { { 5, 0, 5, 11, 4, 11 } });
        map.put("uscm_petri_dishes", new int[][] { { 5, 0, 5, 11, 4, 11 } });
        map.put("instrument_tray", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("wy_instrument_tray", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("uscm_instrument_tray", new int[][] { { 3, 0, 5, 13, 2, 11 } });
        map.put("data_pad", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("wy_data_pad", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("uscm_data_pad", new int[][] { { 5, 0, 4, 11, 2, 12 } });
        map.put("desk_lamp", new int[][] { { 2, 0, 6, 11, 9, 11 } });
        map.put("wy_desk_lamp", new int[][] { { 2, 0, 6, 11, 9, 11 } });
        map.put("uscm_desk_lamp", new int[][] { { 2, 0, 6, 11, 9, 11 } });
        map.put("wall_monitor", new int[][] { { 2, 3, 12, 14, 13, 16 } });
        map.put("wy_wall_monitor", new int[][] { { 2, 3, 12, 14, 13, 16 } });
        map.put("uscm_wall_monitor", new int[][] { { 2, 3, 12, 14, 13, 16 } });
        map.put("sample_carousel", new int[][] { { 3, 0, 3, 13, 6, 13 } });
        map.put("wy_sample_carousel", new int[][] { { 3, 0, 3, 13, 6, 13 } });
        map.put("uscm_sample_carousel", new int[][] { { 3, 0, 3, 13, 6, 13 } });
    }

    private static void boxes7(Map<String, int[][]> map) {
        map.put("portable_light", new int[][] { { 4, 0, 4, 12, 12, 12 } });
        map.put("wy_portable_light", new int[][] { { 4, 0, 4, 12, 12, 12 } });
        map.put("uscm_portable_light", new int[][] { { 4, 0, 4, 12, 12, 12 } });
        map.put("desktop_terrarium", new int[][] { { 2, 0, 3, 14, 13, 13 } });
        map.put("wy_desktop_terrarium", new int[][] { { 2, 0, 3, 14, 14, 13 } });
        map.put("uscm_desktop_terrarium", new int[][] { { 2, 0, 3, 14, 14, 13 } });
        map.put("tall_growth_chamber", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_tall_growth_chamber", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("uscm_tall_growth_chamber", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put(
            "wide_grow_rack",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 15, 15 }, { 0, 0, 1, 16, 15, 15 } }
        );
        map.put(
            "wy_wide_grow_rack",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 15, 15 }, { 0, 0, 1, 16, 15, 15 } }
        );
        map.put(
            "uscm_wide_grow_rack",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 15, 15 }, { 0, 0, 1, 16, 15, 15 } }
        );
        map.put(
            "hydroponic_cabinet",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "wy_hydroponic_cabinet",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "uscm_hydroponic_cabinet",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "climate_grow_chamber",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_climate_grow_chamber",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_climate_grow_chamber",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("automated_planter", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("wy_automated_planter", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("uscm_automated_planter", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("hanging_botanical_pod", new int[][] { { 4, 2, 4, 12, 16, 12 } });
        map.put("wy_hanging_botanical_pod", new int[][] { { 4, 1, 4, 12, 16, 12 } });
        map.put("uscm_hanging_botanical_pod", new int[][] { { 4, 2, 4, 12, 16, 12 } });
        map.put("wall_plant_chamber", new int[][] { { 2, 2, 8, 14, 14, 16 } });
        map.put("wy_wall_plant_chamber", new int[][] { { 2, 2, 8, 14, 15, 16 } });
        map.put("uscm_wall_plant_chamber", new int[][] { { 2, 1, 8, 14, 14, 16 } });
        map.put("aquatic_terrarium", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("wy_aquatic_terrarium", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("uscm_aquatic_terrarium", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("fungal_grow_chamber", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_fungal_grow_chamber", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("uscm_fungal_grow_chamber", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put(
            "vertical_bio_dome",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_vertical_bio_dome",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_vertical_bio_dome",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("root_observation_tank", new int[][] { { 3, 0, 4, 13, 11, 12 } });
        map.put("wy_root_observation_tank", new int[][] { { 3, 0, 3, 13, 11, 12 } });
        map.put("uscm_root_observation_tank", new int[][] { { 3, 0, 3, 13, 11, 12 } });
        map.put("seed_germination_incubator", new int[][] { { 3, 0, 3, 13, 10, 13 } });
        map.put("wy_seed_germination_incubator", new int[][] { { 3, 0, 3, 13, 10, 13 } });
        map.put("uscm_seed_germination_incubator", new int[][] { { 3, 0, 3, 13, 10, 13 } });
        map.put("botanical_examination_bench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 1, 0, 3, 14, 9, 13 } });
        map.put("wy_botanical_examination_bench", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 1, 0, 3, 14, 9, 13 } });
        map.put(
            "uscm_botanical_examination_bench",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 1, 0, 3, 14, 9, 13 } }
        );
        map.put("nutrient_reservoir", new int[][] { { 2, 0, 1, 16, 16, 14 } });
        map.put("wy_nutrient_reservoir", new int[][] { { 2, 0, 1, 16, 16, 14 } });
        map.put("uscm_nutrient_reservoir", new int[][] { { 2, 0, 1, 16, 16, 14 } });
        map.put("genetics_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_genetics_workbench", new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } });
        map.put("uscm_genetics_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("dna_sequencer", new int[][] { { 2, 0, 1, 14, 16, 15 }, { 2, 0, 2, 14, 16, 15 } });
        map.put("wy_dna_sequencer", new int[][] { { 2, 0, 1, 14, 16, 15 }, { 2, 0, 2, 14, 16, 15 } });
        map.put("uscm_dna_sequencer", new int[][] { { 2, 0, 1, 14, 16, 15 }, { 2, 0, 2, 14, 16, 15 } });
        map.put(
            "splicing_workstation",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 2, 0, 3, 16, 12, 14 }, { 4, 0, 8, 14, 8, 13 } }
        );
        map.put(
            "wy_splicing_workstation",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 2, 0, 3, 16, 12, 14 }, { 4, 0, 8, 14, 8, 13 } }
        );
        map.put(
            "uscm_splicing_workstation",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 2, 0, 3, 16, 12, 14 }, { 4, 0, 8, 14, 8, 13 } }
        );
        map.put("pcr_machine", new int[][] { { 3, 0, 3, 13, 7, 13 } });
        map.put("wy_pcr_machine", new int[][] { { 3, 0, 3, 13, 7, 13 } });
        map.put("uscm_pcr_machine", new int[][] { { 3, 0, 3, 13, 7, 13 } });
    }

    private static void boxes8(Map<String, int[][]> map) {
        map.put("gel_electrophoresis_unit", new int[][] { { 2, 0, 5, 15, 4, 12 } });
        map.put("wy_gel_electrophoresis_unit", new int[][] { { 2, 0, 5, 15, 5, 12 } });
        map.put("uscm_gel_electrophoresis_unit", new int[][] { { 2, 0, 4, 15, 4, 12 } });
        map.put("tissue_culture_station", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_tissue_culture_station", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_tissue_culture_station", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("cryogenic_sample_storage", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_cryogenic_sample_storage", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_cryogenic_sample_storage", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("clone_sample_pod", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_clone_sample_pod", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_clone_sample_pod", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 16, 14 } });
        map.put("microarray_station", new int[][] { { 2, 0, 4, 14, 9, 13 } });
        map.put("wy_microarray_station", new int[][] { { 2, 0, 3, 14, 9, 13 } });
        map.put("uscm_microarray_station", new int[][] { { 2, 0, 3, 14, 9, 13 } });
        map.put("gene_analysis_terminal", new int[][] { { 2, 0, 4, 14, 16, 14 }, { 3, 0, 5, 13, 8, 14 } });
        map.put("wy_gene_analysis_terminal", new int[][] { { 2, 0, 3, 14, 16, 14 }, { 3, 0, 5, 13, 8, 14 } });
        map.put("uscm_gene_analysis_terminal", new int[][] { { 2, 0, 4, 14, 16, 14 }, { 3, 0, 5, 13, 8, 14 } });
        map.put("specimen_freezer", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 15, 15 } });
        map.put("wy_specimen_freezer", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 15, 15 } });
        map.put("uscm_specimen_freezer", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 15, 15 } });
        map.put("reagent_mixer", new int[][] { { 4, 0, 4, 12, 10, 12 } });
        map.put("wy_reagent_mixer", new int[][] { { 4, 0, 3, 12, 10, 12 } });
        map.put("uscm_reagent_mixer", new int[][] { { 4, 0, 3, 12, 10, 12 } });
        map.put(
            "biosafety_cabinet",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "wy_biosafety_cabinet",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "uscm_biosafety_cabinet",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put("biohazard_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_biohazard_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_biohazard_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("virus_incubator", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_virus_incubator", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put("uscm_virus_incubator", new int[][] { { 1, 0, 2, 15, 16, 15 }, { 1, 0, 2, 15, 16, 15 } });
        map.put(
            "containment_glovebox",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } }
        );
        map.put(
            "wy_containment_glovebox",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } }
        );
        map.put(
            "uscm_containment_glovebox",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } }
        );
        map.put(
            "isolation_chamber",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_isolation_chamber",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_isolation_chamber",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("decontamination_shower", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("wy_decontamination_shower", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("uscm_decontamination_shower", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("autoclave", new int[][] { { 1, 0, 1, 15, 14, 15 } });
        map.put("wy_autoclave", new int[][] { { 1, 0, 1, 15, 14, 15 } });
        map.put("uscm_autoclave", new int[][] { { 1, 0, 1, 15, 14, 15 } });
        map.put("hazmat_storage", new int[][] { { 1, 0, 1, 15, 15, 15 } });
        map.put("wy_hazmat_storage", new int[][] { { 1, 0, 1, 15, 15, 15 } });
        map.put("uscm_hazmat_storage", new int[][] { { 1, 0, 1, 15, 15, 15 } });
        map.put("fluid_storage_tank", new int[][] { { 2, 0, 1, 16, 16, 14 } });
        map.put("wy_fluid_storage_tank", new int[][] { { 2, 0, 1, 16, 16, 14 } });
        map.put("uscm_fluid_storage_tank", new int[][] { { 2, 0, 1, 16, 16, 14 } });
        map.put("sample_freezer", new int[][] { { 1, 0, 1, 15, 14, 15 } });
        map.put("wy_sample_freezer", new int[][] { { 1, 0, 1, 15, 14, 15 } });
        map.put("uscm_sample_freezer", new int[][] { { 1, 0, 1, 15, 14, 15 } });
        map.put("pathogen_analyzer", new int[][] { { 2, 0, 2, 14, 7, 13 } });
        map.put("wy_pathogen_analyzer", new int[][] { { 2, 0, 2, 14, 7, 13 } });
        map.put("uscm_pathogen_analyzer", new int[][] { { 2, 0, 2, 14, 7, 13 } });
        map.put("waste_disposal_unit", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_waste_disposal_unit", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_waste_disposal_unit", new int[][] { { 1, 0, 1, 15, 16, 15 } });
    }

    private static void boxes9(Map<String, int[][]> map) {
        map.put("quarantine_specimen_case", new int[][] { { 3, 0, 4, 13, 10, 12 } });
        map.put("wy_quarantine_specimen_case", new int[][] { { 3, 0, 3, 13, 10, 12 } });
        map.put("uscm_quarantine_specimen_case", new int[][] { { 3, 0, 3, 13, 10, 12 } });
        map.put(
            "crystal_growth_chamber",
            new int[][] { { 0, 0, 2, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 } }
        );
        map.put(
            "wy_crystal_growth_chamber",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 } }
        );
        map.put(
            "uscm_crystal_growth_chamber",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 }, { 0, 0, 2, 16, 16, 15 } }
        );
        map.put("crystal_sample", new int[][] { { 4, 0, 3, 12, 7, 12 } });
        map.put("wy_crystal_sample", new int[][] { { 4, 0, 3, 12, 7, 12 } });
        map.put("uscm_crystal_sample", new int[][] { { 4, 0, 3, 12, 7, 12 } });
        map.put("geology_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_geology_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_geology_workbench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("rock_analyzer", new int[][] { { 2, 0, 2, 14, 8, 13 } });
        map.put("wy_rock_analyzer", new int[][] { { 2, 0, 2, 14, 8, 13 } });
        map.put("uscm_rock_analyzer", new int[][] { { 2, 0, 2, 14, 8, 13 } });
        map.put("crystal_display_case", new int[][] { { 2, 0, 2, 14, 16, 14 }, { 2, 0, 2, 14, 15, 14 } });
        map.put("wy_crystal_display_case", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 15, 14 } });
        map.put("uscm_crystal_display_case", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 15, 14 } });
        map.put("geode_cutter", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_geode_cutter", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_geode_cutter", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("mineral_press", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("wy_mineral_press", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("uscm_mineral_press", new int[][] { { 2, 0, 2, 14, 16, 14 } });
        map.put("spectrometer", new int[][] { { 2, 0, 5, 14, 10, 13 } });
        map.put("wy_spectrometer", new int[][] { { 2, 0, 4, 14, 10, 13 } });
        map.put("uscm_spectrometer", new int[][] { { 2, 0, 4, 14, 10, 13 } });
        map.put("thin_section_station", new int[][] { { 2, 0, 4, 14, 12, 13 } });
        map.put("wy_thin_section_station", new int[][] { { 2, 0, 3, 14, 12, 13 } });
        map.put("uscm_thin_section_station", new int[][] { { 2, 0, 3, 14, 12, 13 } });
        map.put("rock_saw", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_rock_saw", new int[][] { { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_rock_saw", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put("core_sample_rack", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("wy_core_sample_rack", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("uscm_core_sample_rack", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("seismic_monitor", new int[][] { { 2, 0, 1, 14, 14, 14 } });
        map.put("wy_seismic_monitor", new int[][] { { 2, 0, 1, 14, 14, 14 } });
        map.put("uscm_seismic_monitor", new int[][] { { 2, 0, 1, 14, 14, 14 } });
        map.put("crystal_cluster_small", new int[][] { { 3, 0, 4, 13, 11, 13 } });
        map.put("wy_crystal_cluster_small", new int[][] { { 3, 0, 3, 13, 11, 13 } });
        map.put("uscm_crystal_cluster_small", new int[][] { { 3, 0, 4, 13, 11, 13 } });
        map.put("geode_formation", new int[][] { { 2, 0, 3, 14, 11, 14 } });
        map.put("wy_geode_formation", new int[][] { { 2, 0, 2, 14, 11, 14 } });
        map.put("uscm_geode_formation", new int[][] { { 2, 0, 3, 14, 12, 14 } });
        map.put("mineral_pedestal", new int[][] { { 3, 0, 3, 13, 16, 13 } });
        map.put("wy_mineral_pedestal", new int[][] { { 3, 0, 3, 13, 16, 13 } });
        map.put("uscm_mineral_pedestal", new int[][] { { 3, 0, 3, 13, 16, 13 } });
        map.put("wall_mineral_collection", new int[][] { { 1, 1, 12, 16, 15, 16 }, { 0, 1, 12, 15, 15, 16 } });
        map.put("wy_wall_mineral_collection", new int[][] { { 1, 1, 12, 16, 16, 16 }, { 0, 1, 12, 15, 16, 16 } });
        map.put("uscm_wall_mineral_collection", new int[][] { { 1, 0, 12, 16, 15, 16 }, { 0, 0, 12, 15, 15, 16 } });
        map.put(
            "fossil_display",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 5, 0, 7, 15, 5, 9 }, { 12, 0, 6, 16, 3, 10 } }
        );
        map.put(
            "wy_fossil_display",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 5, 0, 7, 15, 5, 9 }, { 12, 0, 6, 16, 3, 10 } }
        );
        map.put(
            "uscm_fossil_display",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 5, 0, 7, 15, 5, 9 }, { 12, 0, 6, 16, 3, 10 } }
        );
        map.put("specimen_tank", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("wy_specimen_tank", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("uscm_specimen_tank", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } });
        map.put("vertical_specimen_chamber", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_vertical_specimen_chamber", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 0, 15, 16, 15 } });
        map.put("uscm_vertical_specimen_chamber", new int[][] { { 1, 0, 0, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
    }

    private static void boxes10(Map<String, int[][]> map) {
        map.put("skeleton_display", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 7, 0, 8, 11, 10, 11 } });
        map.put("wy_skeleton_display", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 7, 0, 8, 11, 10, 11 } });
        map.put("uscm_skeleton_display", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 7, 0, 8, 11, 10, 11 } });
        map.put("organ_display_case", new int[][] { { 3, 0, 2, 13, 12, 13 } });
        map.put("wy_organ_display_case", new int[][] { { 3, 0, 2, 13, 12, 13 } });
        map.put("uscm_organ_display_case", new int[][] { { 3, 0, 2, 13, 12, 13 } });
        map.put(
            "xenomorph_specimen_tank",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_xenomorph_specimen_tank",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_xenomorph_specimen_tank",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "anatomy_table",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 4, 16, 14, 13 }, { 0, 0, 7, 16, 12, 13 } }
        );
        map.put(
            "wy_anatomy_table",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 4, 16, 14, 13 }, { 0, 0, 7, 16, 12, 13 } }
        );
        map.put(
            "uscm_anatomy_table",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 4, 16, 14, 13 }, { 0, 0, 7, 16, 12, 13 } }
        );
        map.put("preservation_pod", new int[][] { { 4, 0, 3, 12, 12, 12 } });
        map.put("wy_preservation_pod", new int[][] { { 4, 0, 3, 12, 12, 12 } });
        map.put("uscm_preservation_pod", new int[][] { { 4, 0, 3, 12, 12, 12 } });
        map.put(
            "specimen_shelf",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 14, 15 }, { 0, 0, 1, 16, 14, 15 } }
        );
        map.put(
            "wy_specimen_shelf",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 14, 15 }, { 0, 0, 1, 16, 14, 15 } }
        );
        map.put(
            "uscm_specimen_shelf",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 14, 15 }, { 0, 0, 1, 16, 14, 15 } }
        );
        map.put("jar_rack", new int[][] { { 2, 0, 5, 14, 7, 11 } });
        map.put("wy_jar_rack", new int[][] { { 2, 0, 4, 14, 7, 11 } });
        map.put("uscm_jar_rack", new int[][] { { 2, 0, 4, 14, 7, 11 } });
        map.put("tissue_storage", new int[][] { { 1, 0, 2, 15, 14, 15 } });
        map.put("wy_tissue_storage", new int[][] { { 1, 0, 2, 15, 14, 15 } });
        map.put("uscm_tissue_storage", new int[][] { { 1, 0, 2, 15, 14, 15 } });
        map.put("specimen_locker", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_specimen_locker", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_specimen_locker", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("potted_plant_set", new int[][] { { 2, 0, 5, 15, 10, 11 } });
        map.put("wy_potted_plant_set", new int[][] { { 2, 0, 5, 15, 10, 11 } });
        map.put("uscm_potted_plant_set", new int[][] { { 2, 0, 4, 15, 10, 11 } });
        map.put("hanging_vine_cluster", new int[][] { { 3, 0, 12, 14, 15, 16 } });
        map.put("wy_hanging_vine_cluster", new int[][] { { 3, 0, 12, 14, 16, 16 } });
        map.put("uscm_hanging_vine_cluster", new int[][] { { 3, 0, 12, 14, 15, 16 } });
        map.put("seed_tray", new int[][] { { 2, 0, 3, 14, 6, 12 } });
        map.put("wy_seed_tray", new int[][] { { 2, 0, 3, 14, 6, 12 } });
        map.put("uscm_seed_tray", new int[][] { { 2, 0, 3, 14, 6, 12 } });
        map.put("plant_sample", new int[][] { { 5, 0, 4, 11, 9, 11 } });
        map.put("wy_plant_sample", new int[][] { { 5, 0, 4, 11, 10, 11 } });
        map.put("uscm_plant_sample", new int[][] { { 5, 0, 4, 11, 9, 12 } });
        map.put("fungus_culture_jar", new int[][] { { 5, 0, 5, 11, 9, 11 } });
        map.put("wy_fungus_culture_jar", new int[][] { { 5, 0, 5, 11, 10, 11 } });
        map.put("uscm_fungus_culture_jar", new int[][] { { 5, 0, 4, 11, 9, 11 } });
        map.put("growth_media_jar", new int[][] { { 5, 0, 5, 11, 9, 11 } });
        map.put("wy_growth_media_jar", new int[][] { { 5, 0, 5, 11, 10, 11 } });
        map.put("uscm_growth_media_jar", new int[][] { { 5, 0, 4, 11, 9, 11 } });
        map.put("sample_vial_rack", new int[][] { { 2, 0, 6, 14, 8, 10 } });
        map.put("wy_sample_vial_rack", new int[][] { { 2, 0, 5, 14, 8, 10 } });
        map.put("uscm_sample_vial_rack", new int[][] { { 2, 0, 6, 14, 8, 11 } });
        map.put("dna_sample_canister", new int[][] { { 5, 0, 4, 11, 11, 11 } });
        map.put("wy_dna_sample_canister", new int[][] { { 5, 0, 4, 11, 11, 11 } });
        map.put("uscm_dna_sample_canister", new int[][] { { 5, 0, 4, 11, 11, 11 } });
        map.put("virus_sample_canister", new int[][] { { 5, 0, 4, 11, 12, 11 } });
        map.put("wy_virus_sample_canister", new int[][] { { 5, 0, 4, 11, 12, 11 } });
        map.put("uscm_virus_sample_canister", new int[][] { { 5, 0, 4, 11, 12, 11 } });
        map.put("rock_sample", new int[][] { { 3, 0, 4, 13, 5, 12 } });
        map.put("wy_rock_sample", new int[][] { { 3, 0, 4, 13, 5, 12 } });
        map.put("uscm_rock_sample", new int[][] { { 3, 0, 3, 13, 5, 12 } });
        map.put("core_sample", new int[][] { { 1, 0, 6, 16, 4, 10 } });
        map.put("wy_core_sample", new int[][] { { 1, 0, 5, 16, 4, 10 } });
        map.put("uscm_core_sample", new int[][] { { 1, 0, 5, 16, 4, 10 } });
    }

    private static void boxes11(Map<String, int[][]> map) {
        map.put("pipette_rack", new int[][] { { 4, 0, 5, 12, 9, 11 } });
        map.put("wy_pipette_rack", new int[][] { { 4, 0, 4, 12, 9, 11 } });
        map.put("uscm_pipette_rack", new int[][] { { 4, 0, 5, 12, 9, 12 } });
        map.put("scalpel_tray", new int[][] { { 3, 0, 5, 13, 3, 11 } });
        map.put("wy_scalpel_tray", new int[][] { { 3, 0, 4, 13, 3, 11 } });
        map.put("uscm_scalpel_tray", new int[][] { { 3, 0, 5, 13, 3, 12 } });
        map.put("specimen_notebook", new int[][] { { 4, 0, 5, 12, 3, 11 } });
        map.put("wy_specimen_notebook", new int[][] { { 4, 0, 5, 12, 3, 11 } });
        map.put("uscm_specimen_notebook", new int[][] { { 4, 0, 4, 12, 3, 11 } });
        map.put("research_whiteboard", new int[][] { { 1, 1, 12, 16, 15, 16 }, { 0, 1, 12, 15, 15, 16 } });
        map.put("wy_research_whiteboard", new int[][] { { 1, 1, 12, 16, 16, 16 }, { 0, 1, 12, 15, 16, 16 } });
        map.put("uscm_research_whiteboard", new int[][] { { 1, 0, 12, 16, 15, 16 }, { 0, 0, 12, 15, 15, 16 } });
        map.put("biohazard_sign", new int[][] { { 3, 3, 14, 13, 13, 16 } });
        map.put("wy_biohazard_sign", new int[][] { { 3, 3, 14, 13, 14, 16 } });
        map.put("uscm_biohazard_sign", new int[][] { { 3, 2, 14, 13, 13, 16 } });
        map.put("geological_field_case", new int[][] { { 2, 0, 3, 14, 8, 12 } });
        map.put("wy_geological_field_case", new int[][] { { 2, 0, 3, 14, 8, 12 } });
        map.put("uscm_geological_field_case", new int[][] { { 2, 0, 3, 14, 8, 12 } });
        map.put("vertical_weapon_rack", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 } });
        map.put("wy_vertical_weapon_rack", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 } });
        map.put("uscm_vertical_weapon_rack", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 } });
        map.put(
            "dual_weapon_rack",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 } }
        );
        map.put(
            "wy_dual_weapon_rack",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 } }
        );
        map.put(
            "uscm_dual_weapon_rack",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 }, { 0, 0, 6, 16, 16, 14 } }
        );
        map.put("wall_weapon_rack", new int[][] { { 1, 1, 11, 16, 16, 16 }, { 0, 1, 11, 15, 16, 16 } });
        map.put("wy_wall_weapon_rack", new int[][] { { 1, 0, 11, 16, 16, 16 }, { 0, 0, 11, 15, 16, 16 } });
        map.put("uscm_wall_weapon_rack", new int[][] { { 1, 1, 11, 16, 16, 16 }, { 0, 1, 11, 15, 16, 16 } });
        map.put("modular_weapon_rack", new int[][] { { 1, 0, 5, 15, 16, 13 }, { 1, 0, 5, 15, 16, 13 } });
        map.put("wy_modular_weapon_rack", new int[][] { { 1, 0, 5, 15, 16, 13 }, { 1, 0, 4, 15, 16, 13 } });
        map.put("uscm_modular_weapon_rack", new int[][] { { 1, 0, 4, 15, 16, 13 }, { 1, 0, 5, 15, 16, 13 } });
        map.put(
            "armory_display_case",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "wy_armory_display_case",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "uscm_armory_display_case",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "gear_cage",
            new int[][] {
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 } }
        );
        map.put(
            "wy_gear_cage",
            new int[][] {
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 0, 16, 16, 15 },
                { 0, 0, 0, 16, 16, 15 },
                { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "uscm_gear_cage",
            new int[][] {
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 0, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 },
                { 0, 0, 1, 16, 16, 15 } }
        );
        map.put(
            "ammo_gear_shelf",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 15, 15 }, { 0, 0, 1, 16, 15, 15 } }
        );
        map.put(
            "wy_ammo_gear_shelf",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 15, 15 }, { 0, 0, 1, 16, 15, 15 } }
        );
        map.put(
            "uscm_ammo_gear_shelf",
            new int[][] { { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 1, 16, 15, 15 }, { 0, 0, 1, 16, 15, 15 } }
        );
        map.put(
            "weapon_maintenance_bench",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 11, 16, 10, 14 },
                { 0, 0, 11, 16, 10, 14 } }
        );
        map.put(
            "wy_weapon_maintenance_bench",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 11, 16, 10, 14 },
                { 0, 0, 11, 16, 10, 14 } }
        );
        map.put(
            "uscm_weapon_maintenance_bench",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 11, 16, 10, 14 },
                { 0, 0, 11, 16, 10, 14 } }
        );
        map.put(
            "mapping_table",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_mapping_table",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_mapping_table",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "ops_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 10, 14 } }
        );
        map.put(
            "wy_ops_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 10, 14 } }
        );
        map.put(
            "uscm_ops_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 10, 14 } }
        );
        map.put(
            "multi_monitor_station",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "wy_multi_monitor_station",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "uscm_multi_monitor_station",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "tactical_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 10, 14 } }
        );
        map.put(
            "wy_tactical_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 10, 14 } }
        );
        map.put(
            "uscm_tactical_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 10, 14 } }
        );
        map.put("security_console", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 1, 0, 2, 15, 15, 14 } });
        map.put("wy_security_console", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 1, 0, 2, 15, 15, 14 } });
        map.put("uscm_security_console", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 1, 0, 2, 15, 15, 14 } });
        map.put(
            "comms_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "wy_comms_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "uscm_comms_console",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 10, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
    }

    private static void boxes12(Map<String, int[][]> map) {
        map.put(
            "surveillance_station",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "wy_surveillance_station",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put(
            "uscm_surveillance_station",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } }
        );
        map.put("holo_projector", new int[][] { { 3, 0, 3, 13, 15, 13 } });
        map.put("wy_holo_projector", new int[][] { { 3, 0, 2, 13, 15, 13 } });
        map.put("uscm_holo_projector", new int[][] { { 3, 0, 2, 13, 15, 13 } });
        map.put("command_terminal", new int[][] { { 2, 0, 3, 14, 16, 14 }, { 3, 0, 4, 13, 9, 13 } });
        map.put("wy_command_terminal", new int[][] { { 2, 0, 2, 14, 16, 14 }, { 3, 0, 4, 13, 9, 13 } });
        map.put("uscm_command_terminal", new int[][] { { 2, 0, 3, 14, 16, 14 }, { 3, 0, 4, 13, 9, 13 } });
        map.put(
            "briefing_table",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_briefing_table",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_briefing_table",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wall_display_array",
            new int[][] {
                { 0, 2, 12, 16, 16, 16 },
                { 1, 2, 12, 16, 16, 16 },
                { 0, 2, 12, 15, 16, 16 },
                { 1, 0, 12, 16, 15, 16 },
                { 0, 0, 12, 16, 15, 16 },
                { 0, 0, 12, 15, 15, 16 } }
        );
        map.put(
            "wy_wall_display_array",
            new int[][] {
                { 0, 1, 12, 16, 16, 16 },
                { 1, 1, 12, 16, 16, 16 },
                { 0, 1, 12, 15, 16, 16 },
                { 1, 0, 12, 16, 15, 16 },
                { 0, 0, 12, 16, 15, 16 },
                { 0, 0, 12, 15, 15, 16 } }
        );
        map.put(
            "uscm_wall_display_array",
            new int[][] {
                { 0, 2, 12, 16, 16, 16 },
                { 1, 2, 12, 16, 16, 16 },
                { 0, 2, 12, 15, 16, 16 },
                { 1, 0, 12, 16, 15, 16 },
                { 0, 0, 12, 16, 15, 16 },
                { 0, 0, 12, 15, 15, 16 } }
        );
        map.put("planning_board", new int[][] { { 1, 1, 13, 16, 15, 16 }, { 0, 1, 13, 15, 15, 16 } });
        map.put("wy_planning_board", new int[][] { { 1, 0, 13, 16, 15, 16 }, { 0, 0, 13, 15, 15, 16 } });
        map.put("uscm_planning_board", new int[][] { { 1, 1, 13, 16, 15, 16 }, { 0, 1, 13, 15, 15, 16 } });
        map.put("data_server_rack", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_data_server_rack", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_data_server_rack", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("comms_rack", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("wy_comms_rack", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("uscm_comms_rack", new int[][] { { 1, 0, 1, 15, 16, 15 }, { 1, 0, 1, 15, 16, 15 } });
        map.put("lathe", new int[][] { { 0, 0, 2, 16, 16, 13 }, { 0, 0, 3, 16, 16, 13 }, { 0, 0, 4, 16, 8, 12 } });
        map.put("wy_lathe", new int[][] { { 0, 0, 2, 16, 16, 13 }, { 0, 0, 3, 16, 16, 13 }, { 0, 0, 4, 16, 8, 12 } });
        map.put("uscm_lathe", new int[][] { { 0, 0, 2, 16, 16, 13 }, { 0, 0, 3, 16, 16, 13 }, { 0, 0, 4, 16, 8, 12 } });
        map.put(
            "cnc_mill",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_cnc_mill",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_cnc_mill",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("drill_press", new int[][] { { 2, 0, 3, 14, 16, 14 }, { 4, 0, 4, 16, 15, 14 } });
        map.put("wy_drill_press", new int[][] { { 2, 0, 2, 14, 16, 14 }, { 4, 0, 4, 16, 15, 14 } });
        map.put("uscm_drill_press", new int[][] { { 2, 0, 2, 14, 16, 14 }, { 4, 0, 4, 16, 15, 14 } });
        map.put("welder", new int[][] { { 2, 0, 3, 14, 16, 13 }, { 4, 0, 6, 12, 14, 12 } });
        map.put("wy_welder", new int[][] { { 2, 0, 3, 14, 16, 13 }, { 4, 0, 6, 12, 14, 12 } });
        map.put("uscm_welder", new int[][] { { 2, 0, 3, 14, 16, 13 }, { 4, 0, 6, 12, 14, 12 } });
        map.put("parts_washer", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_parts_washer", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put("uscm_parts_washer", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put(
            "hydraulic_press",
            new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 3, 16, 16, 13 }, { 0, 0, 3, 16, 16, 13 } }
        );
        map.put(
            "wy_hydraulic_press",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 3, 16, 16, 13 }, { 0, 0, 3, 16, 16, 13 } }
        );
        map.put(
            "uscm_hydraulic_press",
            new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 0, 0, 3, 16, 16, 13 }, { 0, 0, 3, 16, 16, 13 } }
        );
        map.put(
            "assembly_rig",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 5 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 11, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_assembly_rig",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 5 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 11, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_assembly_rig",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 5 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 11, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "frame_welder",
            new int[][] {
                { 0, 0, 0, 16, 11, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 11, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 2, 16, 14, 16 },
                { 0, 10, 12, 16, 14, 16 },
                { 0, 0, 2, 16, 14, 16 },
                { 0, 0, 0, 16, 14, 14 },
                { 0, 10, 0, 16, 14, 4 },
                { 0, 0, 0, 16, 14, 14 } }
        );
        map.put(
            "wy_frame_welder",
            new int[][] {
                { 0, 0, 0, 16, 11, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 11, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 1, 16, 14, 16 },
                { 0, 9, 1, 16, 14, 16 },
                { 0, 0, 1, 16, 14, 16 },
                { 0, 0, 0, 16, 14, 14 },
                { 0, 10, 0, 16, 14, 4 },
                { 0, 0, 0, 16, 14, 14 } }
        );
        map.put(
            "uscm_frame_welder",
            new int[][] {
                { 0, 0, 0, 16, 11, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 11, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 2, 16, 14, 16 },
                { 0, 10, 12, 16, 14, 16 },
                { 0, 0, 2, 16, 14, 16 },
                { 0, 0, 0, 16, 14, 14 },
                { 0, 10, 0, 16, 14, 4 },
                { 0, 0, 0, 16, 14, 14 } }
        );
        map.put(
            "parts_fabricator",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "wy_parts_fabricator",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put(
            "uscm_parts_fabricator",
            new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 }, { 0, 0, 0, 16, 16, 15 } }
        );
        map.put("table_saw", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("wy_table_saw", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("uscm_table_saw", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 } });
        map.put("band_saw", new int[][] { { 2, 0, 3, 14, 16, 14 }, { 3, 0, 5, 14, 14, 12 } });
        map.put("wy_band_saw", new int[][] { { 2, 0, 2, 14, 16, 14 }, { 3, 0, 5, 14, 14, 12 } });
        map.put("uscm_band_saw", new int[][] { { 2, 0, 2, 14, 16, 14 }, { 3, 0, 5, 14, 14, 12 } });
        map.put("cold_saw", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put("wy_cold_saw", new int[][] { { 1, 0, 2, 15, 16, 15 } });
        map.put("uscm_cold_saw", new int[][] { { 1, 0, 2, 15, 16, 15 } });
    }

    private static void boxes13(Map<String, int[][]> map) {
        map.put("bench_grinder", new int[][] { { 3, 0, 5, 13, 6, 11 } });
        map.put("wy_bench_grinder", new int[][] { { 3, 0, 4, 13, 6, 11 } });
        map.put("uscm_bench_grinder", new int[][] { { 3, 0, 5, 13, 6, 11 } });
        map.put("cybernetics_bench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_cybernetics_bench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_cybernetics_bench", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("prosthetic_assembly", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_prosthetic_assembly", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_prosthetic_assembly", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("neural_interface", new int[][] { { 2, 0, 2, 14, 16, 16 }, { 2, 0, 0, 14, 16, 14 } });
        map.put("wy_neural_interface", new int[][] { { 2, 0, 1, 14, 16, 16 }, { 2, 0, 0, 14, 16, 14 } });
        map.put("uscm_neural_interface", new int[][] { { 2, 0, 1, 14, 16, 16 }, { 2, 0, 0, 14, 16, 14 } });
        map.put(
            "limb_fabricator",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_limb_fabricator",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_limb_fabricator",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "exoskeleton_rig",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 13, 16, 16, 16 },
                { 0, 0, 10, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 3 },
                { 0, 0, 0, 16, 16, 3 },
                { 0, 0, 13, 16, 14, 16 },
                { 0, 0, 13, 16, 14, 16 },
                { 0, 0, 0, 16, 14, 3 },
                { 0, 0, 0, 16, 14, 3 } }
        );
        map.put(
            "wy_exoskeleton_rig",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 13, 16, 16, 16 },
                { 0, 0, 10, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 3 },
                { 0, 0, 0, 16, 16, 3 },
                { 0, 0, 13, 16, 14, 16 },
                { 0, 0, 13, 16, 14, 16 },
                { 0, 0, 0, 16, 14, 3 },
                { 0, 0, 0, 16, 14, 3 } }
        );
        map.put(
            "uscm_exoskeleton_rig",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 13, 16, 16, 16 },
                { 0, 0, 10, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 3 },
                { 0, 0, 0, 16, 16, 3 },
                { 0, 0, 13, 16, 14, 16 },
                { 0, 0, 13, 16, 14, 16 },
                { 0, 0, 0, 16, 14, 3 },
                { 0, 0, 0, 16, 14, 3 } }
        );
        map.put("synth_repair_station", new int[][] { { 0, 0, 2, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 1, 0, 5, 16, 12, 13 } });
        map.put("wy_synth_repair_station", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 1, 0, 5, 16, 12, 13 } });
        map.put("uscm_synth_repair_station", new int[][] { { 0, 0, 1, 16, 16, 14 }, { 0, 0, 2, 16, 16, 14 }, { 1, 0, 5, 16, 12, 13 } });
        map.put(
            "robot_assembly_bay",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_robot_assembly_bay",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_robot_assembly_bay",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("drone_workstation", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_drone_workstation", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_drone_workstation", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("sentry_turret_build", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("wy_sentry_turret_build", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put("uscm_sentry_turret_build", new int[][] { { 0, 0, 1, 16, 16, 15 }, { 0, 0, 1, 16, 16, 15 } });
        map.put(
            "utility_drone_pad",
            new int[][] { { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 6, 16 } }
        );
        map.put(
            "wy_utility_drone_pad",
            new int[][] { { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 6, 16 } }
        );
        map.put(
            "uscm_utility_drone_pad",
            new int[][] { { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 3, 16 }, { 0, 0, 0, 16, 6, 16 } }
        );
        map.put(
            "robot_frame_rack",
            new int[][] { { 0, 0, 0, 16, 16, 14 }, { 0, 0, 0, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } }
        );
        map.put(
            "wy_robot_frame_rack",
            new int[][] { { 0, 0, 0, 16, 16, 14 }, { 0, 0, 0, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } }
        );
        map.put(
            "uscm_robot_frame_rack",
            new int[][] { { 0, 0, 0, 16, 16, 14 }, { 0, 0, 0, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 }, { 0, 0, 1, 16, 16, 14 } }
        );
        map.put("charging_station", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 14, 14 } });
        map.put("wy_charging_station", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 14, 14 } });
        map.put("uscm_charging_station", new int[][] { { 2, 0, 1, 14, 16, 14 }, { 2, 0, 2, 14, 14, 14 } });
        map.put(
            "cosmetic_crafter",
            new int[][] {
                { 0, 2, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 2, 0, 16, 16, 16 },
                { 0, 0, 2, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 15, 16, 16 },
                { 4, 0, 2, 16, 5, 16 },
                { 0, 0, 2, 16, 16, 16 },
                { 0, 0, 1, 15, 16, 16 },
                { 4, 0, 0, 16, 13, 14 },
                { 0, 0, 0, 16, 16, 14 },
                { 0, 0, 0, 15, 16, 14 } }
        );
        map.put(
            "wy_cosmetic_crafter",
            new int[][] {
                { 0, 2, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 2, 0, 16, 16, 16 },
                { 0, 0, 2, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 15, 16, 16 },
                { 4, 0, 2, 16, 5, 16 },
                { 0, 0, 2, 16, 16, 16 },
                { 0, 0, 1, 16, 16, 16 },
                { 4, 0, 0, 16, 13, 14 },
                { 0, 0, 0, 16, 16, 14 },
                { 0, 0, 0, 16, 16, 14 } }
        );
        map.put(
            "uscm_cosmetic_crafter",
            new int[][] {
                { 0, 2, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 2, 0, 16, 16, 16 },
                { 0, 0, 2, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 15, 16, 16 },
                { 3, 0, 2, 16, 5, 16 },
                { 0, 0, 2, 16, 16, 16 },
                { 0, 0, 1, 15, 16, 16 },
                { 4, 0, 0, 16, 13, 14 },
                { 0, 0, 0, 16, 16, 14 },
                { 0, 0, 0, 15, 16, 14 } }
        );
    }

    /** The Working Steve pieces (build_all.py, from their real cubes). Same cubes in every edition. */
    private static void boxes14(Map<String, int[][]> map) {
        map.put(
            "robot_assembly_bay_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_robot_assembly_bay_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_robot_assembly_bay_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "robot_assembly_chair",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_robot_assembly_chair",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_robot_assembly_chair",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "robot_assembly_chair_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_robot_assembly_chair_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_robot_assembly_chair_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "broken_robot_chair_headless",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_broken_robot_chair_headless",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_broken_robot_chair_headless",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "broken_robot_chair_headless_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_broken_robot_chair_headless_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_broken_robot_chair_headless_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "broken_robot_chair_limbless",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_broken_robot_chair_limbless",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_broken_robot_chair_limbless",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "broken_robot_chair_limbless_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_broken_robot_chair_limbless_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_broken_robot_chair_limbless_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "broken_robot_chair_torso",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_broken_robot_chair_torso",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_broken_robot_chair_torso",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "broken_robot_chair_torso_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "wy_broken_robot_chair_torso_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put(
            "uscm_broken_robot_chair_torso_dressed",
            new int[][] {
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 },
                { 0, 0, 0, 16, 16, 16 } }
        );
        map.put("synth_torso_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 1, 0, 0, 16, 8, 16 } });
        map.put("wy_synth_torso_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 1, 0, 0, 16, 8, 16 } });
        map.put("uscm_synth_torso_bench", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 1, 0, 0, 16, 8, 16 } });
        map.put("synth_torso_bench_dressed", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 9, 16 } });
        map.put("wy_synth_torso_bench_dressed", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 9, 16 } });
        map.put("uscm_synth_torso_bench_dressed", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 9, 16 } });
        map.put(
            "synth_head_bench",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 2, 0, 1, 16, 11, 15 }, { 0, 0, 1, 16, 11, 16 } }
        );
        map.put(
            "wy_synth_head_bench",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 2, 0, 1, 16, 11, 15 }, { 0, 0, 1, 16, 11, 16 } }
        );
        map.put(
            "uscm_synth_head_bench",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 2, 0, 1, 16, 11, 15 }, { 0, 0, 1, 16, 11, 16 } }
        );
        map.put(
            "synth_head_bench_dressed",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 1, 0, 1, 16, 12, 15 }, { 0, 0, 1, 16, 12, 16 } }
        );
        map.put(
            "wy_synth_head_bench_dressed",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 1, 0, 1, 16, 12, 15 }, { 0, 0, 1, 16, 12, 16 } }
        );
        map.put(
            "uscm_synth_head_bench_dressed",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 1, 0, 1, 16, 12, 15 }, { 0, 0, 1, 16, 12, 16 } }
        );
        map.put("damaged_synth_table", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 8, 16 } });
        map.put("wy_damaged_synth_table", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 8, 16 } });
        map.put("uscm_damaged_synth_table", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 8, 16 } });
        map.put("damaged_synth_table_dressed", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 9, 16 } });
        map.put("wy_damaged_synth_table_dressed", new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 9, 16 } });
        map.put(
            "uscm_damaged_synth_table_dressed",
            new int[][] { { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 16, 16 }, { 0, 0, 0, 16, 9, 16 } }
        );
        map.put(
            "standing_robot_frame_rack",
            new int[][] {
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 5, 16, 16, 14 },
                { 0, 0, 5, 16, 16, 14 },
                { 0, 0, 2, 16, 8, 14 },
                { 0, 0, 2, 16, 8, 14 } }
        );
        map.put(
            "wy_standing_robot_frame_rack",
            new int[][] {
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 5, 16, 16, 14 },
                { 0, 0, 5, 16, 16, 14 },
                { 0, 0, 2, 16, 8, 14 },
                { 0, 0, 2, 16, 8, 14 } }
        );
        map.put(
            "uscm_standing_robot_frame_rack",
            new int[][] {
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 5, 16, 16, 14 },
                { 0, 0, 5, 16, 16, 14 },
                { 0, 0, 2, 16, 8, 14 },
                { 0, 0, 2, 16, 8, 14 } }
        );
        map.put(
            "standing_robot_frame_rack_dressed",
            new int[][] {
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 4, 16, 16, 14 },
                { 0, 0, 4, 16, 16, 14 },
                { 0, 0, 2, 16, 8, 14 },
                { 0, 0, 2, 16, 8, 14 } }
        );
        map.put(
            "wy_standing_robot_frame_rack_dressed",
            new int[][] {
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 4, 16, 16, 14 },
                { 0, 0, 4, 16, 16, 14 },
                { 0, 0, 2, 16, 8, 14 },
                { 0, 0, 2, 16, 8, 14 } }
        );
        map.put(
            "uscm_standing_robot_frame_rack_dressed",
            new int[][] {
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 1, 16, 16, 14 },
                { 0, 0, 4, 16, 16, 14 },
                { 0, 0, 4, 16, 16, 14 },
                { 0, 0, 2, 16, 8, 14 },
                { 0, 0, 2, 16, 8, 14 } }
        );
    }

    private static void hidden0(Map<String, Set<String>> map) {
        map.put("lab_bench", Set.of("gUppFrame", "gUppRack", "gUscmCrates", "gUscmFrame", "gWyFrame", "gWyRacks"));
        map.put("wy_lab_bench", Set.of("gIndFrame", "gIndRiser", "gUppFrame", "gUppRack", "gUscmCrates", "gUscmFrame"));
        map.put("uscm_lab_bench", Set.of("gIndFrame", "gIndRiser", "gUppFrame", "gUppRack", "gWyFrame", "gWyRacks"));
        map.put("lab_chair", Set.of("gSeat", "gUppBack", "gUscmBack", "gWyBack"));
        map.put("wy_lab_chair", Set.of("gIndStool", "gUppBack", "gUscmBack"));
        map.put("uscm_lab_chair", Set.of("gIndStool", "gUppBack", "gWyBack"));
        map.put(
            "storage_cabinet",
            Set.of(
                "gUppLatch",
                "gUppLatchDoorLeft",
                "gUscmLatch",
                "gUscmLatchDoorLeft",
                "gWyLatch",
                "gWyLatchDoorLeft",
                "gWyLatchDoorRight"
            )
        );
        map.put(
            "wy_storage_cabinet",
            Set.of(
                "gIndLatch",
                "gIndLatchDoorLeft",
                "gIndLatchDoorRight",
                "gUppLatch",
                "gUppLatchDoorLeft",
                "gUscmLatch",
                "gUscmLatchDoorLeft"
            )
        );
        map.put(
            "uscm_storage_cabinet",
            Set.of(
                "gIndLatch",
                "gIndLatchDoorLeft",
                "gIndLatchDoorRight",
                "gUppLatch",
                "gUppLatchDoorLeft",
                "gWyLatch",
                "gWyLatchDoorLeft",
                "gWyLatchDoorRight"
            )
        );
        map.put("lab_terminal", Set.of("gButtonDeck", "gUppVent", "gUscmColumn", "gWyWedge"));
        map.put("wy_lab_terminal", Set.of("gButtonDeck", "gIndSideStrip", "gUppVent", "gUscmColumn"));
        map.put("uscm_lab_terminal", Set.of("gIndSideStrip", "gKeyboard", "gUppVent", "gWyWedge"));
        map.put("equipment_cart", Set.of("gUppCabinet", "gUscmCrates", "gWyDrawers"));
        map.put("wy_equipment_cart", Set.of("gIndShelf", "gUppCabinet", "gUscmCrates"));
        map.put("uscm_equipment_cart", Set.of("gIndShelf", "gUppCabinet", "gWyDrawers"));
        map.put("microscope", Set.of("gUppLamp", "gWyBinocular"));
        map.put("wy_microscope", Set.of("gUppLamp"));
        map.put("uscm_microscope", Set.of("gUppLamp", "gWyBinocular"));
        map.put("centrifuge", Set.of("gUppBand", "gUscmHandles", "gWyDome"));
        map.put("wy_centrifuge", Set.of("gHandle", "gUppBand", "gUscmHandles"));
        map.put("uscm_centrifuge", Set.of("gUppBand", "gWyDome"));
        map.put("specimen_jar", Set.of("gUscmGuards"));
        map.put("wy_specimen_jar", Set.of("gUscmGuards"));
        map.put("uscm_specimen_jar", Set.of());
        map.put("sample_analyzer", Set.of("gUppPanel", "gUscmGuards", "gWyTopScreen"));
        map.put("wy_sample_analyzer", Set.of("gUppPanel", "gUscmGuards"));
        map.put("uscm_sample_analyzer", Set.of("gUppPanel", "gWyTopScreen"));
        map.put("sample_rack", Set.of());
        map.put("wy_sample_rack", Set.of());
        map.put("uscm_sample_rack", Set.of());
        map.put("exam_bed", Set.of("gUppPanel", "gUscmCross", "gWyBase"));
        map.put("wy_exam_bed", Set.of("gUppPanel", "gUscmCross"));
        map.put("uscm_exam_bed", Set.of("gUppPanel", "gWyBase"));
        map.put("surgical_light", Set.of("gUppStar", "gWyLogo"));
        map.put("wy_surgical_light", Set.of("gUppStar"));
        map.put("uscm_surgical_light", Set.of("gUppStar", "gWyLogo"));
        map.put("privacy_screen", Set.of("gUscmBase"));
        map.put("wy_privacy_screen", Set.of("gUscmBase"));
        map.put("uscm_privacy_screen", Set.of());
        map.put("wall_cabinet", Set.of("gUppStripe"));
        map.put("wy_wall_cabinet", Set.of("gUppStripe"));
        map.put("uscm_wall_cabinet", Set.of("gUppStripe"));
        map.put("medical_station", Set.of("gUscmCase"));
        map.put("wy_medical_station", Set.of("gUscmCase"));
        map.put("uscm_medical_station", Set.of());
        map.put("cryo_support_unit", Set.of("gUppBand"));
        map.put("wy_cryo_support_unit", Set.of("gUppBand"));
        map.put("uscm_cryo_support_unit", Set.of("gUppBand"));
        map.put("bunk_bed", Set.of("gPanels", "gUppBlanket", "gUscmFootlocker"));
        map.put("wy_bunk_bed", Set.of("gIndBars", "gUppBlanket", "gUscmFootlocker"));
        map.put("uscm_bunk_bed", Set.of("gIndBars", "gUppBlanket"));
        map.put("dining_set", Set.of("gUppCushions", "gUscmRations"));
        map.put("wy_dining_set", Set.of("gUppCushions", "gUscmRations"));
        map.put("uscm_dining_set", Set.of("gUppCushions"));
        map.put("habitat_locker", Set.of("gWyDoor"));
        map.put("wy_habitat_locker", Set.of("gDoors"));
        map.put("uscm_habitat_locker", Set.of("gWyDoor"));
        map.put("sofa", Set.of("gUppTrim", "gUscmStraps"));
        map.put("wy_sofa", Set.of("gUppTrim", "gUscmStraps"));
        map.put("uscm_sofa", Set.of("gUppTrim"));
    }

    private static void hidden1(Map<String, Set<String>> map) {
        map.put("refrigerator", Set.of("gUppLatch", "gUppLatchDoorMain", "gUscmCorners"));
        map.put("wy_refrigerator", Set.of("gUppLatch", "gUppLatchDoorMain", "gUscmCorners"));
        map.put("uscm_refrigerator", Set.of("gUppLatch", "gUppLatchDoorMain"));
        map.put("control_desk", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_control_desk", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_control_desk", Set.of("gUppStar", "gWyTrim"));
        map.put("office_chair", Set.of("gUppTrim"));
        map.put("wy_office_chair", Set.of("gUppTrim"));
        map.put("uscm_office_chair", Set.of("gUppTrim"));
        map.put(
            "shelving_unit",
            Set.of(
                "gUppCans",
                "gUppCansSpot1",
                "gUppCansSpot6",
                "gUscmCrates",
                "gUscmCratesSpot1",
                "gUscmCratesSpot3",
                "gWyBins",
                "gWyBinsSpot1",
                "gWyBinsSpot6"
            )
        );
        map.put(
            "wy_shelving_unit",
            Set.of("gUppCans", "gUppCansSpot1", "gUppCansSpot6", "gUscmCrates", "gUscmCratesSpot1", "gUscmCratesSpot3")
        );
        map.put("uscm_shelving_unit", Set.of("gUppCans", "gUppCansSpot1", "gUppCansSpot6", "gWyBins", "gWyBinsSpot1", "gWyBinsSpot6"));
        map.put("vending_machine", Set.of("gUppStar", "gWyLogo"));
        map.put("wy_vending_machine", Set.of("gUppStar"));
        map.put("uscm_vending_machine", Set.of("gUppStar", "gWyLogo"));
        map.put("small_table", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_small_table", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_small_table", Set.of("gUppStar", "gWyTrim"));
        map.put("long_table", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_long_table", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_long_table", Set.of("gUppStar", "gWyTrim"));
        map.put("large_table", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_large_table", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_large_table", Set.of("gUppStar", "gWyTrim"));
        map.put("counter_unit", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_counter_unit", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_counter_unit", Set.of("gUppStar", "gWyTrim"));
        map.put("plain_desk", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_plain_desk", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_plain_desk", Set.of("gUppStar", "gWyTrim"));
        map.put("bare_lab_bench", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_bare_lab_bench", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_bare_lab_bench", Set.of("gUppStar", "gWyTrim"));
        map.put("side_table", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_side_table", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_side_table", Set.of("gUppStar", "gWyTrim"));
        map.put("junction_box", Set.of("gUppPlate", "gUscmArmor", "gWyStripe"));
        map.put("wy_junction_box", Set.of("gUppPlate", "gUscmArmor"));
        map.put("uscm_junction_box", Set.of("gUppPlate", "gWyStripe"));
        map.put("pipe_section", Set.of("gUppInsulation", "gWyJoints"));
        map.put("wy_pipe_section", Set.of("gUppInsulation"));
        map.put("uscm_pipe_section", Set.of("gUppInsulation", "gWyJoints"));
        map.put("vent_panel", Set.of("gUppHood", "gUscmBars"));
        map.put("wy_vent_panel", Set.of("gUppHood", "gUscmBars"));
        map.put("uscm_vent_panel", Set.of("gUppHood"));
        map.put("cable_tray", Set.of());
        map.put("wy_cable_tray", Set.of());
        map.put("uscm_cable_tray", Set.of());
        map.put("data_panel", Set.of("gUppDials", "gUscmGuard", "gWyLogo"));
        map.put("wy_data_panel", Set.of("gUppDials", "gUscmGuard"));
        map.put("uscm_data_panel", Set.of("gUppDials", "gWyLogo"));
        map.put("conduit_section", Set.of("gUppPower"));
        map.put("wy_conduit_section", Set.of("gUppPower"));
        map.put("uscm_conduit_section", Set.of("gUppPower"));
        map.put("ceiling_rail", Set.of("gUscmTrolley", "gWyCover"));
        map.put("wy_ceiling_rail", Set.of("gUscmTrolley"));
        map.put("uscm_ceiling_rail", Set.of("gWyCover"));
        map.put("armored_panel", Set.of("gUppStar", "gUscmHazard"));
        map.put("wy_armored_panel", Set.of("gUppStar", "gUscmHazard"));
        map.put("uscm_armored_panel", Set.of("gUppStar"));
    }

    private static void hidden2(Map<String, Set<String>> map) {
        map.put("vent_fan", Set.of("gUscmCage", "gWyGrille"));
        map.put("wy_vent_fan", Set.of("gUscmCage"));
        map.put("uscm_vent_fan", Set.of("gWyGrille"));
        map.put("support_bracket", Set.of("gUppGusset"));
        map.put("wy_support_bracket", Set.of("gUppGusset"));
        map.put("uscm_support_bracket", Set.of("gUppGusset"));
        map.put("cable_panel", Set.of("gUppStar"));
        map.put("wy_cable_panel", Set.of("gUppStar"));
        map.put("uscm_cable_panel", Set.of("gUppStar"));
        map.put("split_panel", Set.of("gUppStar", "gUscmHazard", "gWyStripe"));
        map.put("wy_split_panel", Set.of("gUppStar", "gUscmHazard"));
        map.put("uscm_split_panel", Set.of("gUppStar", "gWyStripe"));
        map.put("pipe_cluster", Set.of("gUppBands"));
        map.put("wy_pipe_cluster", Set.of("gUppBands"));
        map.put("uscm_pipe_cluster", Set.of("gUppBands"));
        map.put("cable_bundle", Set.of());
        map.put("wy_cable_bundle", Set.of());
        map.put("uscm_cable_bundle", Set.of());
        map.put("beam_section", Set.of("gUppStar", "gWyCover"));
        map.put("wy_beam_section", Set.of("gUppStar"));
        map.put("uscm_beam_section", Set.of("gUppStar", "gWyCover"));
        map.put("hanging_conduits", Set.of("gUppBands"));
        map.put("wy_hanging_conduits", Set.of("gUppBands"));
        map.put("uscm_hanging_conduits", Set.of("gUppBands"));
        map.put("junction_hub", Set.of());
        map.put("wy_junction_hub", Set.of());
        map.put("uscm_junction_hub", Set.of());
        map.put("filter_box", Set.of("gUppHood", "gWyWindow"));
        map.put("wy_filter_box", Set.of("gUppHood"));
        map.put("uscm_filter_box", Set.of("gUppHood", "gWyWindow"));
        map.put("access_panel", Set.of("gUscmStencil"));
        map.put("wy_access_panel", Set.of("gUscmStencil"));
        map.put("uscm_access_panel", Set.of());
        map.put("stowage_rack", Set.of("gUscmStraps"));
        map.put("wy_stowage_rack", Set.of("gUscmStraps"));
        map.put("uscm_stowage_rack", Set.of());
        map.put("tool_mount", Set.of("gUppStar", "gUscmMags"));
        map.put("wy_tool_mount", Set.of("gUppStar", "gUscmMags"));
        map.put("uscm_tool_mount", Set.of("gUppStar"));
        map.put("trash_bin", Set.of());
        map.put("wy_trash_bin", Set.of());
        map.put("uscm_trash_bin", Set.of());
        map.put("recycling_bin", Set.of());
        map.put("wy_recycling_bin", Set.of());
        map.put("uscm_recycling_bin", Set.of());
        map.put("biohazard_bin", Set.of());
        map.put("wy_biohazard_bin", Set.of());
        map.put("uscm_biohazard_bin", Set.of());
        map.put("janitor_cart", Set.of("gUscmBox"));
        map.put("wy_janitor_cart", Set.of("gUscmBox"));
        map.put("uscm_janitor_cart", Set.of());
        map.put("maintenance_kit", Set.of());
        map.put("wy_maintenance_kit", Set.of());
        map.put("uscm_maintenance_kit", Set.of());
        map.put("utility_cart", Set.of("gUppBox", "gWyBins"));
        map.put("wy_utility_cart", Set.of("gUppBox"));
        map.put("uscm_utility_cart", Set.of("gUppBox", "gWyBins"));
        map.put("work_light", Set.of("gUscmCage"));
        map.put("wy_work_light", Set.of("gUscmCage"));
        map.put("uscm_work_light", Set.of());
    }

    private static void hidden3(Map<String, Set<String>> map) {
        map.put("stove", Set.of("gUppHood", "gUscmRails"));
        map.put("wy_stove", Set.of("gUppHood", "gUscmRails"));
        map.put("uscm_stove", Set.of("gUppHood"));
        map.put("sink_unit", Set.of("gUscmLocker", "gWyMirror"));
        map.put("wy_sink_unit", Set.of("gUscmLocker"));
        map.put("uscm_sink_unit", Set.of("gWyMirror"));
        map.put("toilet", Set.of("gUppPipe"));
        map.put("wy_toilet", Set.of("gUppPipe"));
        map.put("uscm_toilet", Set.of("gUppPipe"));
        map.put("shower", Set.of("gWyPanel"));
        map.put("wy_shower", Set.of());
        map.put("uscm_shower", Set.of("gWyPanel"));
        map.put("food_dispenser", Set.of("gUppBadge", "gUscmStencil", "gWyLogo"));
        map.put("wy_food_dispenser", Set.of("gUppBadge", "gUscmStencil"));
        map.put("uscm_food_dispenser", Set.of("gUppBadge", "gWyLogo"));
        map.put("coffee_machine", Set.of("gUppSamovar"));
        map.put("wy_coffee_machine", Set.of("gUppSamovar"));
        map.put("uscm_coffee_machine", Set.of("gUppSamovar"));
        map.put("water_cooler", Set.of("gUscmGuards"));
        map.put("wy_water_cooler", Set.of("gUscmGuards"));
        map.put("uscm_water_cooler", Set.of());
        map.put("microwave", Set.of("gUppStar"));
        map.put("wy_microwave", Set.of("gUppStar"));
        map.put("uscm_microwave", Set.of("gUppStar"));
        map.put("water_dispenser", Set.of("gUscmGuards", "gWyLogo"));
        map.put("wy_water_dispenser", Set.of("gUscmGuards"));
        map.put("uscm_water_dispenser", Set.of("gWyLogo"));
        map.put("heater_unit", Set.of("gUppStar"));
        map.put("wy_heater_unit", Set.of("gUppStar"));
        map.put("uscm_heater_unit", Set.of("gUppStar"));
        map.put("ration_warmer", Set.of());
        map.put("wy_ration_warmer", Set.of());
        map.put("uscm_ration_warmer", Set.of());
        map.put("cargo_crate", Set.of("gUppBands", "gWyRidge"));
        map.put("wy_cargo_crate", Set.of("gUppBands"));
        map.put("uscm_cargo_crate", Set.of("gUppBands", "gWyRidge"));
        map.put("pallet", Set.of("gUppSacks", "gUscmCans", "gWyCases"));
        map.put("wy_pallet", Set.of("gIndBoxes", "gUppSacks", "gUscmCans"));
        map.put("uscm_pallet", Set.of("gIndBoxes", "gUppSacks", "gWyCases"));
        map.put("maintenance_workbench", Set.of("gUppDrawers", "gUscmShelf", "gWyCabinet"));
        map.put("wy_maintenance_workbench", Set.of("gUppDrawers", "gUscmShelf"));
        map.put("uscm_maintenance_workbench", Set.of("gUppDrawers", "gWyCabinet"));
        map.put("tool_chest", Set.of("gUppLid", "gUppLidLid"));
        map.put("wy_tool_chest", Set.of("gUppLid", "gUppLidLid"));
        map.put("uscm_tool_chest", Set.of("gUppLid", "gUppLidLid"));
        map.put("security_desk", Set.of("gUppStar", "gUscmArmor", "gWyLogo"));
        map.put("wy_security_desk", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_security_desk", Set.of("gUppStar", "gWyLogo"));
        map.put("checkpoint_scanner", Set.of("gUscmGuards"));
        map.put("wy_checkpoint_scanner", Set.of("gUscmGuards"));
        map.put("uscm_checkpoint_scanner", Set.of());
        map.put("tool_cart", Set.of("gUscmBox"));
        map.put("wy_tool_cart", Set.of("gUscmBox"));
        map.put("uscm_tool_cart", Set.of());
        map.put("ammo_rack", Set.of("gUppBelts", "gWySeals"));
        map.put("wy_ammo_rack", Set.of("gUppBelts"));
        map.put("uscm_ammo_rack", Set.of("gUppBelts", "gWySeals"));
        map.put("armory_locker", Set.of("gUppStar", "gUppStarGrille", "gWyPanel", "gWyPanelGrille"));
        map.put("wy_armory_locker", Set.of("gUppStar", "gUppStarGrille"));
        map.put("uscm_armory_locker", Set.of("gUppStar", "gUppStarGrille", "gWyPanel", "gWyPanelGrille"));
    }

    private static void hidden4(Map<String, Set<String>> map) {
        map.put("security_checkpoint", Set.of("gUscmHazard", "gWyStripe"));
        map.put("wy_security_checkpoint", Set.of("gUscmHazard"));
        map.put("uscm_security_checkpoint", Set.of("gWyStripe"));
        map.put("security_gate", Set.of("gUppStar", "gUscmHazard", "gWyCovers"));
        map.put("wy_security_gate", Set.of("gUppStar", "gUscmHazard"));
        map.put("uscm_security_gate", Set.of("gUppStar", "gWyCovers"));
        map.put("turnstile", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_turnstile", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_turnstile", Set.of("gUppStar", "gWyTrim"));
        map.put("field_supply_case", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_field_supply_case", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_field_supply_case", Set.of("gUppStar", "gWyTrim"));
        map.put("hydro_tray", Set.of("gUppBand", "gUscmHandles", "gWyLight"));
        map.put("wy_hydro_tray", Set.of("gUppBand", "gUscmHandles"));
        map.put("uscm_hydro_tray", Set.of("gUppBand", "gWyLight"));
        map.put("grow_rack", Set.of());
        map.put("wy_grow_rack", Set.of());
        map.put("uscm_grow_rack", Set.of());
        map.put("arcade_machine", Set.of("gUppStar"));
        map.put("wy_arcade_machine", Set.of("gUppStar"));
        map.put("uscm_arcade_machine", Set.of("gUppStar"));
        map.put("exercise_bench", Set.of("gUppPad", "gUscmWeights"));
        map.put("wy_exercise_bench", Set.of("gUppPad", "gUscmWeights"));
        map.put("uscm_exercise_bench", Set.of("gUppPad"));
        map.put("hydroponic_unit", Set.of("gUppStar", "gUscmArmor"));
        map.put("wy_hydroponic_unit", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_hydroponic_unit", Set.of("gUppStar"));
        map.put("plant_cabinet", Set.of());
        map.put("wy_plant_cabinet", Set.of());
        map.put("uscm_plant_cabinet", Set.of());
        map.put("entertainment_console", Set.of("gUppSpeakers"));
        map.put("wy_entertainment_console", Set.of("gUppSpeakers"));
        map.put("uscm_entertainment_console", Set.of("gUppSpeakers"));
        map.put("armor_stand", Set.of("gUppPlate", "gWyPlate"));
        map.put("wy_armor_stand", Set.of("gUppPlate"));
        map.put("uscm_armor_stand", Set.of("gUppPlate", "gWyPlate"));
        map.put("botanical_table", Set.of());
        map.put("wy_botanical_table", Set.of());
        map.put("uscm_botanical_table", Set.of());
        map.put("recreation_table", Set.of());
        map.put("wy_recreation_table", Set.of());
        map.put("uscm_recreation_table", Set.of());
        map.put("desktop_terminal", Set.of("gUppStar", "gWyWedge"));
        map.put("wy_desktop_terminal", Set.of("gUppStar"));
        map.put("uscm_desktop_terminal", Set.of("gUppStar", "gWyWedge"));
        map.put("keyboard", Set.of("gUscmCase"));
        map.put("wy_keyboard", Set.of("gUscmCase"));
        map.put("uscm_keyboard", Set.of());
        map.put("paperwork_stack", Set.of());
        map.put("wy_paperwork_stack", Set.of());
        map.put("uscm_paperwork_stack", Set.of());
        map.put("clipboard", Set.of());
        map.put("wy_clipboard", Set.of());
        map.put("uscm_clipboard", Set.of());
        map.put("book_stack", Set.of());
        map.put("wy_book_stack", Set.of());
        map.put("uscm_book_stack", Set.of());
        map.put("coffee_mug", Set.of());
        map.put("wy_coffee_mug", Set.of());
        map.put("uscm_coffee_mug", Set.of());
    }

    private static void hidden5(Map<String, Set<String>> map) {
        map.put("food_tray", Set.of());
        map.put("wy_food_tray", Set.of());
        map.put("uscm_food_tray", Set.of());
        map.put("tool_tray", Set.of());
        map.put("wy_tool_tray", Set.of());
        map.put("uscm_tool_tray", Set.of());
        map.put("bottles", Set.of());
        map.put("wy_bottles", Set.of());
        map.put("uscm_bottles", Set.of());
        map.put("test_tubes", Set.of());
        map.put("wy_test_tubes", Set.of());
        map.put("uscm_test_tubes", Set.of());
        map.put("sample_case", Set.of());
        map.put("wy_sample_case", Set.of());
        map.put("uscm_sample_case", Set.of());
        map.put("first_aid_kit", Set.of());
        map.put("wy_first_aid_kit", Set.of());
        map.put("uscm_first_aid_kit", Set.of());
        map.put("fire_extinguisher", Set.of("gUscmBracket"));
        map.put("wy_fire_extinguisher", Set.of("gUscmBracket"));
        map.put("uscm_fire_extinguisher", Set.of());
        map.put("spare_hard_hat", Set.of());
        map.put("wy_spare_hard_hat", Set.of());
        map.put("uscm_spare_hard_hat", Set.of());
        map.put("boot_pair", Set.of());
        map.put("wy_boot_pair", Set.of());
        map.put("uscm_boot_pair", Set.of());
        map.put("duffel_bag", Set.of());
        map.put("wy_duffel_bag", Set.of());
        map.put("uscm_duffel_bag", Set.of());
        map.put("toolbox", Set.of());
        map.put("wy_toolbox", Set.of());
        map.put("uscm_toolbox", Set.of());
        map.put("tape_roll", Set.of());
        map.put("wy_tape_roll", Set.of());
        map.put("uscm_tape_roll", Set.of());
        map.put("facility_sign", Set.of());
        map.put("wy_facility_sign", Set.of());
        map.put("uscm_facility_sign", Set.of());
        map.put("handheld_device", Set.of());
        map.put("wy_handheld_device", Set.of());
        map.put("uscm_handheld_device", Set.of());
        map.put("comms_radio", Set.of());
        map.put("wy_comms_radio", Set.of());
        map.put("uscm_comms_radio", Set.of());
        map.put("file_stack", Set.of());
        map.put("wy_file_stack", Set.of());
        map.put("uscm_file_stack", Set.of());
        map.put("alarm_siren", Set.of());
        map.put("wy_alarm_siren", Set.of());
        map.put("uscm_alarm_siren", Set.of());
        map.put("intercom", Set.of());
        map.put("wy_intercom", Set.of());
        map.put("uscm_intercom", Set.of());
        map.put("wall_speaker", Set.of());
        map.put("wy_wall_speaker", Set.of());
        map.put("uscm_wall_speaker", Set.of());
        map.put("security_camera", Set.of());
        map.put("wy_security_camera", Set.of());
        map.put("uscm_security_camera", Set.of());
    }

    private static void hidden6(Map<String, Set<String>> map) {
        map.put("wall_clock", Set.of());
        map.put("wy_wall_clock", Set.of());
        map.put("uscm_wall_clock", Set.of());
        map.put("warning_sign", Set.of());
        map.put("wy_warning_sign", Set.of());
        map.put("uscm_warning_sign", Set.of());
        map.put("map_panel", Set.of());
        map.put("wy_map_panel", Set.of());
        map.put("uscm_map_panel", Set.of());
        map.put("electrical_box", Set.of());
        map.put("wy_electrical_box", Set.of());
        map.put("uscm_electrical_box", Set.of());
        map.put("switch_panel", Set.of());
        map.put("wy_switch_panel", Set.of());
        map.put("uscm_switch_panel", Set.of());
        map.put("keypad", Set.of());
        map.put("wy_keypad", Set.of());
        map.put("uscm_keypad", Set.of());
        map.put("wall_handset", Set.of());
        map.put("wy_wall_handset", Set.of());
        map.put("uscm_wall_handset", Set.of());
        map.put("screen_panel", Set.of());
        map.put("wy_screen_panel", Set.of());
        map.put("uscm_screen_panel", Set.of());
        map.put("screen_board", Set.of());
        map.put("wy_screen_board", Set.of());
        map.put("uscm_screen_board", Set.of());
        map.put("pipe_mount", Set.of());
        map.put("wy_pipe_mount", Set.of());
        map.put("uscm_pipe_mount", Set.of());
        map.put("cable_hook", Set.of());
        map.put("wy_cable_hook", Set.of());
        map.put("uscm_cable_hook", Set.of());
        map.put("tool_rack", Set.of());
        map.put("wy_tool_rack", Set.of());
        map.put("uscm_tool_rack", Set.of());
        map.put("coat_hook", Set.of());
        map.put("wy_coat_hook", Set.of());
        map.put("uscm_coat_hook", Set.of());
        map.put("wall_shelf", Set.of());
        map.put("wy_wall_shelf", Set.of());
        map.put("uscm_wall_shelf", Set.of());
        map.put("petri_dishes", Set.of());
        map.put("wy_petri_dishes", Set.of());
        map.put("uscm_petri_dishes", Set.of());
        map.put("instrument_tray", Set.of());
        map.put("wy_instrument_tray", Set.of());
        map.put("uscm_instrument_tray", Set.of());
        map.put("data_pad", Set.of());
        map.put("wy_data_pad", Set.of());
        map.put("uscm_data_pad", Set.of());
        map.put("desk_lamp", Set.of());
        map.put("wy_desk_lamp", Set.of());
        map.put("uscm_desk_lamp", Set.of());
        map.put("wall_monitor", Set.of());
        map.put("wy_wall_monitor", Set.of());
        map.put("uscm_wall_monitor", Set.of());
        map.put("sample_carousel", Set.of());
        map.put("wy_sample_carousel", Set.of());
        map.put("uscm_sample_carousel", Set.of());
    }

    private static void hidden7(Map<String, Set<String>> map) {
        map.put("portable_light", Set.of());
        map.put("wy_portable_light", Set.of());
        map.put("uscm_portable_light", Set.of());
        map.put("desktop_terrarium", Set.of("gUppBand", "gUscmHandle", "gWyTrim"));
        map.put("wy_desktop_terrarium", Set.of("gUppBand", "gUscmHandle"));
        map.put("uscm_desktop_terrarium", Set.of("gUppBand", "gWyTrim"));
        map.put("tall_growth_chamber", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_tall_growth_chamber", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_tall_growth_chamber", Set.of("gUppStar", "gWyTrim"));
        map.put("wide_grow_rack", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_wide_grow_rack", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_wide_grow_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("hydroponic_cabinet", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_hydroponic_cabinet", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_hydroponic_cabinet", Set.of("gUppStar", "gWyTrim"));
        map.put("climate_grow_chamber", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_climate_grow_chamber", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_climate_grow_chamber", Set.of("gUppStar", "gWyTrim"));
        map.put("automated_planter", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_automated_planter", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_automated_planter", Set.of("gUppStar", "gWyTrim"));
        map.put("hanging_botanical_pod", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_hanging_botanical_pod", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_hanging_botanical_pod", Set.of("gUppStar", "gWyTrim"));
        map.put("wall_plant_chamber", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_wall_plant_chamber", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_wall_plant_chamber", Set.of("gUppStar", "gWyTrim"));
        map.put("aquatic_terrarium", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_aquatic_terrarium", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_aquatic_terrarium", Set.of("gUppStar", "gWyTrim"));
        map.put("fungal_grow_chamber", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_fungal_grow_chamber", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_fungal_grow_chamber", Set.of("gUppStar", "gWyTrim"));
        map.put("vertical_bio_dome", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_vertical_bio_dome", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_vertical_bio_dome", Set.of("gUppStar", "gWyTrim"));
        map.put("root_observation_tank", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_root_observation_tank", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_root_observation_tank", Set.of("gUppStar", "gWyTrim"));
        map.put("seed_germination_incubator", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_seed_germination_incubator", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_seed_germination_incubator", Set.of("gUppStar", "gWyTrim"));
        map.put("botanical_examination_bench", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_botanical_examination_bench", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_botanical_examination_bench", Set.of("gUppStar", "gWyTrim"));
        map.put("nutrient_reservoir", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_nutrient_reservoir", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_nutrient_reservoir", Set.of("gUppStar", "gWyTrim"));
        map.put("genetics_workbench", Set.of("gUppPanel", "gUscmCrate", "gWyTrim"));
        map.put("wy_genetics_workbench", Set.of("gUppPanel", "gUscmCrate"));
        map.put("uscm_genetics_workbench", Set.of("gUppPanel", "gWyTrim"));
        map.put("dna_sequencer", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_dna_sequencer", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_dna_sequencer", Set.of("gUppStar", "gWyTrim"));
        map.put("splicing_workstation", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_splicing_workstation", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_splicing_workstation", Set.of("gUppStar", "gWyTrim"));
        map.put("pcr_machine", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_pcr_machine", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_pcr_machine", Set.of("gUppStar", "gWyTrim"));
    }

    private static void hidden8(Map<String, Set<String>> map) {
        map.put("gel_electrophoresis_unit", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_gel_electrophoresis_unit", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_gel_electrophoresis_unit", Set.of("gUppStar", "gWyTrim"));
        map.put("tissue_culture_station", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_tissue_culture_station", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_tissue_culture_station", Set.of("gUppStar", "gWyTrim"));
        map.put("cryogenic_sample_storage", Set.of("gUppStar", "gUppStarDoor", "gUscmArmor", "gUscmArmorDoor", "gWyTrim", "gWyTrimDoor"));
        map.put("wy_cryogenic_sample_storage", Set.of("gUppStar", "gUppStarDoor", "gUscmArmor", "gUscmArmorDoor"));
        map.put("uscm_cryogenic_sample_storage", Set.of("gUppStar", "gUppStarDoor", "gWyTrim", "gWyTrimDoor"));
        map.put("clone_sample_pod", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_clone_sample_pod", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_clone_sample_pod", Set.of("gUppStar", "gWyTrim"));
        map.put("microarray_station", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_microarray_station", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_microarray_station", Set.of("gUppStar", "gWyTrim"));
        map.put("gene_analysis_terminal", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_gene_analysis_terminal", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_gene_analysis_terminal", Set.of("gUppStar", "gWyTrim"));
        map.put("specimen_freezer", Set.of("gUppStar", "gUppStarDoorLow", "gUscmArmor", "gUscmArmorDoorLow", "gWyTrim", "gWyTrimDoorLow"));
        map.put("wy_specimen_freezer", Set.of("gUppStar", "gUppStarDoorLow", "gUscmArmor", "gUscmArmorDoorLow"));
        map.put("uscm_specimen_freezer", Set.of("gUppStar", "gUppStarDoorLow", "gWyTrim", "gWyTrimDoorLow"));
        map.put("reagent_mixer", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_reagent_mixer", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_reagent_mixer", Set.of("gUppStar", "gWyTrim"));
        map.put("biosafety_cabinet", Set.of("gUppStar", "gUscmHazard", "gWyStripe"));
        map.put("wy_biosafety_cabinet", Set.of("gUppStar", "gUscmHazard"));
        map.put("uscm_biosafety_cabinet", Set.of("gUppStar", "gWyStripe"));
        map.put("biohazard_workbench", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_biohazard_workbench", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_biohazard_workbench", Set.of("gUppStar", "gWyTrim"));
        map.put("virus_incubator", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_virus_incubator", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_virus_incubator", Set.of("gUppStar", "gWyTrim"));
        map.put("containment_glovebox", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_containment_glovebox", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_containment_glovebox", Set.of("gUppStar", "gWyTrim"));
        map.put("isolation_chamber", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_isolation_chamber", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_isolation_chamber", Set.of("gUppStar", "gWyTrim"));
        map.put("decontamination_shower", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_decontamination_shower", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_decontamination_shower", Set.of("gUppStar", "gWyTrim"));
        map.put("autoclave", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_autoclave", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_autoclave", Set.of("gUppStar", "gWyTrim"));
        map.put("hazmat_storage", Set.of("gUppStar", "gUppStarDoorLeft", "gUscmArmor", "gWyTrim"));
        map.put("wy_hazmat_storage", Set.of("gUppStar", "gUppStarDoorLeft", "gUscmArmor"));
        map.put("uscm_hazmat_storage", Set.of("gUppStar", "gUppStarDoorLeft", "gWyTrim"));
        map.put("fluid_storage_tank", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_fluid_storage_tank", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_fluid_storage_tank", Set.of("gUppStar", "gWyTrim"));
        map.put("sample_freezer", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_sample_freezer", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_sample_freezer", Set.of("gUppStar", "gWyTrim"));
        map.put("pathogen_analyzer", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_pathogen_analyzer", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_pathogen_analyzer", Set.of("gUppStar", "gWyTrim"));
        map.put("waste_disposal_unit", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_waste_disposal_unit", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_waste_disposal_unit", Set.of("gUppStar", "gWyTrim"));
    }

    private static void hidden9(Map<String, Set<String>> map) {
        map.put("quarantine_specimen_case", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_quarantine_specimen_case", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_quarantine_specimen_case", Set.of("gUppStar", "gWyTrim"));
        map.put("crystal_growth_chamber", Set.of("gUppBand", "gUscmArmor", "gWyStripe"));
        map.put("wy_crystal_growth_chamber", Set.of("gUppBand", "gUscmArmor"));
        map.put("uscm_crystal_growth_chamber", Set.of("gUppBand", "gWyStripe"));
        map.put("crystal_sample", Set.of());
        map.put("wy_crystal_sample", Set.of());
        map.put("uscm_crystal_sample", Set.of());
        map.put("geology_workbench", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_geology_workbench", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_geology_workbench", Set.of("gUppStar", "gWyTrim"));
        map.put("rock_analyzer", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_rock_analyzer", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_rock_analyzer", Set.of("gUppStar", "gWyTrim"));
        map.put("crystal_display_case", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_crystal_display_case", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_crystal_display_case", Set.of("gUppStar", "gWyTrim"));
        map.put("geode_cutter", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_geode_cutter", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_geode_cutter", Set.of("gUppStar", "gWyTrim"));
        map.put("mineral_press", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_mineral_press", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_mineral_press", Set.of("gUppStar", "gWyTrim"));
        map.put("spectrometer", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_spectrometer", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_spectrometer", Set.of("gUppStar", "gWyTrim"));
        map.put("thin_section_station", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_thin_section_station", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_thin_section_station", Set.of("gUppStar", "gWyTrim"));
        map.put("rock_saw", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_rock_saw", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_rock_saw", Set.of("gUppStar", "gWyTrim"));
        map.put("core_sample_rack", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_core_sample_rack", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_core_sample_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("seismic_monitor", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_seismic_monitor", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_seismic_monitor", Set.of("gUppStar", "gWyTrim"));
        map.put("crystal_cluster_small", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_crystal_cluster_small", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_crystal_cluster_small", Set.of("gUppStar", "gWyTrim"));
        map.put("geode_formation", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_geode_formation", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_geode_formation", Set.of("gUppStar", "gWyTrim"));
        map.put("mineral_pedestal", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_mineral_pedestal", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_mineral_pedestal", Set.of("gUppStar", "gWyTrim"));
        map.put("wall_mineral_collection", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_wall_mineral_collection", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_wall_mineral_collection", Set.of("gUppStar", "gWyTrim"));
        map.put("fossil_display", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_fossil_display", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_fossil_display", Set.of("gUppStar", "gWyTrim"));
        map.put("specimen_tank", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_specimen_tank", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_specimen_tank", Set.of("gUppStar", "gWyTrim"));
        map.put("vertical_specimen_chamber", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_vertical_specimen_chamber", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_vertical_specimen_chamber", Set.of("gUppStar", "gWyTrim"));
    }

    private static void hidden10(Map<String, Set<String>> map) {
        map.put("skeleton_display", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_skeleton_display", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_skeleton_display", Set.of("gUppStar", "gWyTrim"));
        map.put("organ_display_case", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_organ_display_case", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_organ_display_case", Set.of("gUppStar", "gWyTrim"));
        map.put("xenomorph_specimen_tank", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_xenomorph_specimen_tank", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_xenomorph_specimen_tank", Set.of("gUppStar", "gWyTrim"));
        map.put("anatomy_table", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_anatomy_table", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_anatomy_table", Set.of("gUppStar", "gWyTrim"));
        map.put("preservation_pod", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_preservation_pod", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_preservation_pod", Set.of("gUppStar", "gWyTrim"));
        map.put("specimen_shelf", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_specimen_shelf", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_specimen_shelf", Set.of("gUppStar", "gWyTrim"));
        map.put("jar_rack", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_jar_rack", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_jar_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("tissue_storage", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_tissue_storage", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_tissue_storage", Set.of("gUppStar", "gWyTrim"));
        map.put("specimen_locker", Set.of("gUppStar", "gUppStarDoor", "gUscmArmor", "gUscmArmorDoor", "gWyTrim", "gWyTrimDoor"));
        map.put("wy_specimen_locker", Set.of("gUppStar", "gUppStarDoor", "gUscmArmor", "gUscmArmorDoor"));
        map.put("uscm_specimen_locker", Set.of("gUppStar", "gUppStarDoor", "gWyTrim", "gWyTrimDoor"));
        map.put("potted_plant_set", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_potted_plant_set", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_potted_plant_set", Set.of("gUppStar", "gWyTrim"));
        map.put("hanging_vine_cluster", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_hanging_vine_cluster", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_hanging_vine_cluster", Set.of("gUppStar", "gWyTrim"));
        map.put("seed_tray", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_seed_tray", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_seed_tray", Set.of("gUppStar", "gWyTrim"));
        map.put("plant_sample", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_plant_sample", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_plant_sample", Set.of("gUppStar", "gWyTrim"));
        map.put("fungus_culture_jar", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_fungus_culture_jar", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_fungus_culture_jar", Set.of("gUppStar", "gWyTrim"));
        map.put("growth_media_jar", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_growth_media_jar", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_growth_media_jar", Set.of("gUppStar", "gWyTrim"));
        map.put("sample_vial_rack", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_sample_vial_rack", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_sample_vial_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("dna_sample_canister", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_dna_sample_canister", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_dna_sample_canister", Set.of("gUppStar", "gWyTrim"));
        map.put("virus_sample_canister", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_virus_sample_canister", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_virus_sample_canister", Set.of("gUppStar", "gWyTrim"));
        map.put("rock_sample", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_rock_sample", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_rock_sample", Set.of("gUppStar", "gWyTrim"));
        map.put("core_sample", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_core_sample", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_core_sample", Set.of("gUppStar", "gWyTrim"));
    }

    private static void hidden11(Map<String, Set<String>> map) {
        map.put("pipette_rack", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_pipette_rack", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_pipette_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("scalpel_tray", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_scalpel_tray", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_scalpel_tray", Set.of("gUppStar", "gWyTrim"));
        map.put("specimen_notebook", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_specimen_notebook", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_specimen_notebook", Set.of("gUppStar", "gWyTrim"));
        map.put("research_whiteboard", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_research_whiteboard", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_research_whiteboard", Set.of("gUppStar", "gWyTrim"));
        map.put("biohazard_sign", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_biohazard_sign", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_biohazard_sign", Set.of("gUppStar", "gWyTrim"));
        map.put("geological_field_case", Set.of("gUppStar", "gUscmArmor", "gWyTrim"));
        map.put("wy_geological_field_case", Set.of("gUppStar", "gUscmArmor"));
        map.put("uscm_geological_field_case", Set.of("gUppStar", "gWyTrim"));
        map.put("vertical_weapon_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_vertical_weapon_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_vertical_weapon_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("dual_weapon_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_dual_weapon_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_dual_weapon_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("wall_weapon_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_wall_weapon_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_wall_weapon_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("modular_weapon_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_modular_weapon_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_modular_weapon_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("armory_display_case", Set.of("gUppStar", "gUppStarDoor", "gUscmStencil", "gWyTrim"));
        map.put("wy_armory_display_case", Set.of("gUppStar", "gUppStarDoor", "gUscmStencil"));
        map.put("uscm_armory_display_case", Set.of("gUppStar", "gUppStarDoor", "gWyTrim"));
        map.put("gear_cage", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_gear_cage", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_gear_cage", Set.of("gUppStar", "gWyTrim"));
        map.put("ammo_gear_shelf", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_ammo_gear_shelf", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_ammo_gear_shelf", Set.of("gUppStar", "gWyTrim"));
        map.put("weapon_maintenance_bench", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_weapon_maintenance_bench", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_weapon_maintenance_bench", Set.of("gUppStar", "gWyTrim"));
        map.put("mapping_table", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_mapping_table", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_mapping_table", Set.of("gUppStar", "gWyTrim"));
        map.put("ops_console", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_ops_console", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_ops_console", Set.of("gUppStar", "gWyTrim"));
        map.put("multi_monitor_station", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_multi_monitor_station", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_multi_monitor_station", Set.of("gUppStar", "gWyTrim"));
        map.put("tactical_console", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_tactical_console", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_tactical_console", Set.of("gUppStar", "gWyTrim"));
        map.put("security_console", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_security_console", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_security_console", Set.of("gUppStar", "gWyTrim"));
        map.put("comms_console", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_comms_console", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_comms_console", Set.of("gUppStar", "gWyTrim"));
    }

    private static void hidden12(Map<String, Set<String>> map) {
        map.put("surveillance_station", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_surveillance_station", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_surveillance_station", Set.of("gUppStar", "gWyTrim"));
        map.put("holo_projector", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_holo_projector", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_holo_projector", Set.of("gUppStar", "gWyTrim"));
        map.put("command_terminal", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_command_terminal", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_command_terminal", Set.of("gUppStar", "gWyTrim"));
        map.put("briefing_table", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_briefing_table", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_briefing_table", Set.of("gUppStar", "gWyTrim"));
        map.put("wall_display_array", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_wall_display_array", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_wall_display_array", Set.of("gUppStar", "gWyTrim"));
        map.put("planning_board", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_planning_board", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_planning_board", Set.of("gUppStar", "gWyTrim"));
        map.put("data_server_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_data_server_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_data_server_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("comms_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_comms_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_comms_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("lathe", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_lathe", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_lathe", Set.of("gUppStar", "gWyTrim"));
        map.put("cnc_mill", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_cnc_mill", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_cnc_mill", Set.of("gUppStar", "gWyTrim"));
        map.put("drill_press", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_drill_press", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_drill_press", Set.of("gUppStar", "gWyTrim"));
        map.put("welder", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_welder", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_welder", Set.of("gUppStar", "gWyTrim"));
        map.put("parts_washer", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_parts_washer", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_parts_washer", Set.of("gUppStar", "gWyTrim"));
        map.put("hydraulic_press", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_hydraulic_press", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_hydraulic_press", Set.of("gUppStar", "gWyTrim"));
        map.put("assembly_rig", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_assembly_rig", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_assembly_rig", Set.of("gUppStar", "gWyTrim"));
        map.put("frame_welder", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_frame_welder", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_frame_welder", Set.of("gUppStar", "gWyTrim"));
        map.put("parts_fabricator", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_parts_fabricator", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_parts_fabricator", Set.of("gUppStar", "gWyTrim"));
        map.put("table_saw", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_table_saw", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_table_saw", Set.of("gUppStar", "gWyTrim"));
        map.put("band_saw", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_band_saw", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_band_saw", Set.of("gUppStar", "gWyTrim"));
        map.put("cold_saw", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_cold_saw", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_cold_saw", Set.of("gUppStar", "gWyTrim"));
    }

    private static void hidden13(Map<String, Set<String>> map) {
        map.put("bench_grinder", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_bench_grinder", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_bench_grinder", Set.of("gUppStar", "gWyTrim"));
        map.put("cybernetics_bench", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_cybernetics_bench", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_cybernetics_bench", Set.of("gUppStar", "gWyTrim"));
        map.put("prosthetic_assembly", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_prosthetic_assembly", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_prosthetic_assembly", Set.of("gUppStar", "gWyTrim"));
        map.put("neural_interface", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_neural_interface", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_neural_interface", Set.of("gUppStar", "gWyTrim"));
        map.put("limb_fabricator", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_limb_fabricator", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_limb_fabricator", Set.of("gUppStar", "gWyTrim"));
        map.put("exoskeleton_rig", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_exoskeleton_rig", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_exoskeleton_rig", Set.of("gUppStar", "gWyTrim"));
        map.put("synth_repair_station", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_synth_repair_station", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_synth_repair_station", Set.of("gUppStar", "gWyTrim"));
        map.put("robot_assembly_bay", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_robot_assembly_bay", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_robot_assembly_bay", Set.of("gUppStar", "gWyTrim"));
        map.put("drone_workstation", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_drone_workstation", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_drone_workstation", Set.of("gUppStar", "gWyTrim"));
        map.put("sentry_turret_build", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_sentry_turret_build", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_sentry_turret_build", Set.of("gUppStar", "gWyTrim"));
        map.put("utility_drone_pad", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_utility_drone_pad", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_utility_drone_pad", Set.of("gUppStar", "gWyTrim"));
        map.put("robot_frame_rack", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_robot_frame_rack", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_robot_frame_rack", Set.of("gUppStar", "gWyTrim"));
        map.put("charging_station", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_charging_station", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_charging_station", Set.of("gUppStar", "gWyTrim"));
        map.put("cosmetic_crafter", Set.of("gUppPlates", "gUscmArmor", "gWyShroud"));
        map.put("wy_cosmetic_crafter", Set.of("gIndPipes", "gUppPlates", "gUscmArmor"));
        map.put("uscm_cosmetic_crafter", Set.of("gIndPipes", "gUppPlates", "gWyShroud"));
    }

    /** The bay's dressed and chair twins keep the bay's edition trims. */
    private static void hidden14(Map<String, Set<String>> map) {
        map.put("robot_assembly_bay_dressed", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_robot_assembly_bay_dressed", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_robot_assembly_bay_dressed", Set.of("gUppStar", "gWyTrim"));
        map.put("robot_assembly_chair", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_robot_assembly_chair", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_robot_assembly_chair", Set.of("gUppStar", "gWyTrim"));
        map.put("robot_assembly_chair_dressed", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_robot_assembly_chair_dressed", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_robot_assembly_chair_dressed", Set.of("gUppStar", "gWyTrim"));
        map.put("broken_robot_chair_headless", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_broken_robot_chair_headless", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_broken_robot_chair_headless", Set.of("gUppStar", "gWyTrim"));
        map.put("broken_robot_chair_headless_dressed", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_broken_robot_chair_headless_dressed", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_broken_robot_chair_headless_dressed", Set.of("gUppStar", "gWyTrim"));
        map.put("broken_robot_chair_limbless", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_broken_robot_chair_limbless", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_broken_robot_chair_limbless", Set.of("gUppStar", "gWyTrim"));
        map.put("broken_robot_chair_limbless_dressed", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_broken_robot_chair_limbless_dressed", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_broken_robot_chair_limbless_dressed", Set.of("gUppStar", "gWyTrim"));
        map.put("broken_robot_chair_torso", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_broken_robot_chair_torso", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_broken_robot_chair_torso", Set.of("gUppStar", "gWyTrim"));
        map.put("broken_robot_chair_torso_dressed", Set.of("gUppStar", "gUscmStencil", "gWyTrim"));
        map.put("wy_broken_robot_chair_torso_dressed", Set.of("gUppStar", "gUscmStencil"));
        map.put("uscm_broken_robot_chair_torso_dressed", Set.of("gUppStar", "gWyTrim"));
    }

    private static void contents0(Map<String, List<String>> map) {
        map.put(
            "desktop_terrarium",
            List.of(
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed",
                "gContentsBone"
            )
        );
        map.put(
            "wy_desktop_terrarium",
            List.of(
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed",
                "gContentsBone"
            )
        );
        map.put(
            "uscm_desktop_terrarium",
            List.of(
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed",
                "gContentsBone"
            )
        );
        map.put("tall_growth_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_tall_growth_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_tall_growth_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wide_grow_rack", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_wide_grow_rack", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_wide_grow_rack", List.of("gContentsPlant", "gContentsFungus"));
        map.put("hydroponic_cabinet", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_hydroponic_cabinet", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_hydroponic_cabinet", List.of("gContentsPlant", "gContentsFungus"));
        map.put("climate_grow_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_climate_grow_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_climate_grow_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("automated_planter", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_automated_planter", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_automated_planter", List.of("gContentsPlant", "gContentsFungus"));
        map.put(
            "hanging_botanical_pod",
            List.of(
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "wy_hanging_botanical_pod",
            List.of(
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "uscm_hanging_botanical_pod",
            List.of(
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put("wall_plant_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_wall_plant_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_wall_plant_chamber", List.of("gContentsPlant", "gContentsFungus"));
        map.put("fungal_grow_chamber", List.of("gContentsFungus", "gContentsPlant"));
        map.put("wy_fungal_grow_chamber", List.of("gContentsFungus", "gContentsPlant"));
        map.put("uscm_fungal_grow_chamber", List.of("gContentsFungus", "gContentsPlant"));
        map.put("vertical_bio_dome", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_vertical_bio_dome", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_vertical_bio_dome", List.of("gContentsPlant", "gContentsFungus"));
        map.put("root_observation_tank", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_root_observation_tank", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_root_observation_tank", List.of("gContentsPlant", "gContentsFungus"));
        map.put("botanical_examination_bench", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_botanical_examination_bench", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_botanical_examination_bench", List.of("gContentsPlant", "gContentsFungus"));
        map.put(
            "crystal_growth_chamber",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "wy_crystal_growth_chamber",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "uscm_crystal_growth_chamber",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "crystal_sample",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "wy_crystal_sample",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "uscm_crystal_sample",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "crystal_display_case",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "wy_crystal_display_case",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "uscm_crystal_display_case",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "crystal_cluster_small",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "wy_crystal_cluster_small",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "uscm_crystal_cluster_small",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "geode_formation",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "wy_geode_formation",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "uscm_geode_formation",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "mineral_pedestal",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "wy_mineral_pedestal",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "uscm_mineral_pedestal",
            List.of("gContentsCrystalPurple", "gContentsCrystalBlue", "gContentsCrystalGreen", "gContentsCrystalRed")
        );
        map.put(
            "specimen_tank",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "wy_specimen_tank",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "uscm_specimen_tank",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "vertical_specimen_chamber",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "wy_vertical_specimen_chamber",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "uscm_vertical_specimen_chamber",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
    }

    private static void contents1(Map<String, List<String>> map) {
        map.put(
            "organ_display_case",
            List.of(
                "gContentsTissue",
                "gContentsOrganism",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "wy_organ_display_case",
            List.of(
                "gContentsTissue",
                "gContentsOrganism",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "uscm_organ_display_case",
            List.of(
                "gContentsTissue",
                "gContentsOrganism",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "xenomorph_specimen_tank",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "wy_xenomorph_specimen_tank",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "uscm_xenomorph_specimen_tank",
            List.of(
                "gContentsOrganism",
                "gContentsTissue",
                "gContentsBone",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "preservation_pod",
            List.of(
                "gContentsTissue",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "wy_preservation_pod",
            List.of(
                "gContentsTissue",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put(
            "uscm_preservation_pod",
            List.of(
                "gContentsTissue",
                "gContentsPlant",
                "gContentsFungus",
                "gContentsCrystalPurple",
                "gContentsCrystalBlue",
                "gContentsCrystalGreen",
                "gContentsCrystalRed"
            )
        );
        map.put("potted_plant_set", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_potted_plant_set", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_potted_plant_set", List.of("gContentsPlant", "gContentsFungus"));
        map.put("plant_sample", List.of("gContentsPlant", "gContentsFungus"));
        map.put("wy_plant_sample", List.of("gContentsPlant", "gContentsFungus"));
        map.put("uscm_plant_sample", List.of("gContentsPlant", "gContentsFungus"));
    }

    private static void motions0(Map<String, List<CosmeticMotion>> map) {
        map.put(
            "storage_cabinet",
            List.of(new CosmeticMotion("gDoorRight", 'y', 90.0F, false), new CosmeticMotion("gDoorLeft", 'y', -90.0F, false))
        );
        map.put("centrifuge", List.of(new CosmeticMotion("gLid", 'y', 30.0F, true)));
        map.put(
            "wall_cabinet",
            List.of(new CosmeticMotion("gGlassDoorRight", 'y', 90.0F, false), new CosmeticMotion("gGlassDoorLeft", 'y', -90.0F, false))
        );
        map.put(
            "habitat_locker",
            List.of(
                new CosmeticMotion("gDoorRight", 'y', 90.0F, false),
                new CosmeticMotion("gDoorLeft", 'y', -90.0F, false),
                new CosmeticMotion("gWyDoor", 'y', 90.0F, false)
            )
        );
        map.put(
            "refrigerator",
            List.of(new CosmeticMotion("gDoorMain", 'y', 90.0F, false), new CosmeticMotion("gDoorFreezer", 'y', 90.0F, false))
        );
        map.put("vent_fan", List.of(new CosmeticMotion("gFan", 'z', 18.0F, true)));
        map.put("tool_chest", List.of(new CosmeticMotion("gLid", 'x', 70.0F, false)));
        map.put("armory_locker", List.of(new CosmeticMotion("gGrille", 'y', 90.0F, false)));
        map.put("tall_growth_chamber", List.of(new CosmeticMotion("gFan", 'y', 12.0F, true)));
        map.put("cryogenic_sample_storage", List.of(new CosmeticMotion("gDoor", 'y', 90.0F, false)));
        map.put(
            "specimen_freezer",
            List.of(new CosmeticMotion("gDoorLow", 'y', 90.0F, false), new CosmeticMotion("gDoorHigh", 'y', 90.0F, false))
        );
        map.put(
            "hazmat_storage",
            List.of(new CosmeticMotion("gDoorRight", 'y', 90.0F, false), new CosmeticMotion("gDoorLeft", 'y', -90.0F, false))
        );
        map.put("sample_freezer", List.of(new CosmeticMotion("gLid", 'x', 70.0F, false)));
        map.put("specimen_locker", List.of(new CosmeticMotion("gDoor", 'y', 90.0F, false)));
        map.put("armory_display_case", List.of(new CosmeticMotion("gDoor", 'y', 90.0F, false)));
        map.put("mapping_table", List.of(new CosmeticMotion("gHoloEmitter", 'y', 1.5F, true)));
        map.put("holo_projector", List.of(new CosmeticMotion("gGlobe", 'y', 3.0F, true)));
        map.put("lathe", List.of(new CosmeticMotion("gChuck", 'x', 24.0F, true)));
        map.put("cnc_mill", List.of(new CosmeticMotion("gCutter", 'y', 30.0F, true)));
        map.put("assembly_rig", List.of(new CosmeticMotion("gArmFront", 'y', 2.0F, true), new CosmeticMotion("gArmBack", 'y', 2.0F, true)));
        map.put("table_saw", List.of(new CosmeticMotion("gBlade", 'x', 36.0F, true)));
        map.put("band_saw", List.of(new CosmeticMotion("gWheelLow", 'z', 20.0F, true), new CosmeticMotion("gWheelHigh", 'z', 20.0F, true)));
        map.put("cold_saw", List.of(new CosmeticMotion("gBlade", 'z', 30.0F, true)));
        map.put("bench_grinder", List.of(new CosmeticMotion("gWheels", 'x', 36.0F, true)));
    }

    private static void fabric0(Map<String, Set<String>> map) {
        map.put("exam_bed", Set.of("gBedding"));
        map.put("privacy_screen", Set.of("gCurtain"));
        map.put("bunk_bed", Set.of("gBedding"));
        map.put("sofa", Set.of("gCushions"));
        map.put("office_chair", Set.of("gCushions", "gHeadrest"));
        map.put("coat_hook", Set.of("gCoat"));
    }

    private static void fabricDefault0(Map<String, Integer> map) {
        map.put("exam_bed", 0x4F5054);
        map.put("wy_exam_bed", 0x545454);
        map.put("uscm_exam_bed", 0x515546);
        map.put("privacy_screen", 0x4F5054);
        map.put("wy_privacy_screen", 0xFFFFFF);
        map.put("uscm_privacy_screen", 0x515546);
        map.put("bunk_bed", 0x4F5054);
        map.put("wy_bunk_bed", 0x545454);
        map.put("uscm_bunk_bed", 0x515546);
        map.put("sofa", 0x4F5054);
        map.put("wy_sofa", 0xFFFFFF);
        map.put("uscm_sofa", 0x515546);
        map.put("office_chair", 0x4F5054);
        map.put("wy_office_chair", 0xFFFFFF);
        map.put("uscm_office_chair", 0x515546);
        map.put("coat_hook", 0x4F5054);
        map.put("wy_coat_hook", 0xFFFFFF);
        map.put("uscm_coat_hook", 0x515546);
    }

    private static void slotBones0(Map<String, String[][]> map) {
        map.put(
            "shelving_unit",
            new String[][] {
                { "gGoodsSpot0" },
                { "gUppCansSpot1", "gUscmCratesSpot1", "gWyBinsSpot1" },
                {},
                { "gUscmCratesSpot3" },
                { "gGoodsSpot4" },
                {},
                { "gUppCansSpot6", "gWyBinsSpot6" },
                {},
                { "gGoodsSpot8" } }
        );
        map.put("wall_shelf", new String[][] { { "gItemsSpot0" }, { "gItemsSpot1" } });
        map.put(
            "specimen_shelf",
            new String[][] {
                { "gJarsSpot0" },
                { "gJarsSpot1" },
                { "gJarsSpot2" },
                { "gJarsSpot3" },
                { "gJarsSpot4" },
                { "gJarsSpot5" },
                { "gJarsSpot6" },
                { "gJarsSpot7" },
                { "gJarsSpot8" },
                { "gJarsSpot9" },
                { "gJarsSpot10" },
                { "gJarsSpot11" },
                { "gJarsSpot12" },
                { "gJarsSpot13" },
                { "gJarsSpot14" } }
        );
        map.put(
            "ammo_gear_shelf",
            new String[][] {
                { "gCansSpot0" },
                { "gCansSpot1" },
                { "gCansSpot2" },
                { "gCansSpot3" },
                { "gCansSpot4" },
                { "gCansSpot5" },
                { "gCansSpot6" },
                { "gCansSpot7" },
                { "gCansSpot8" },
                { "gCansSpot9" },
                { "gCansSpot10" },
                { "gCansSpot11" } }
        );
    }

    private static void seats0(Map<String, float[][]> map) {
        map.put("lab_chair", new float[][] { { 0.0F, 11.0F, 0.0F, 0.0F } });
        map.put("office_chair", new float[][] { { 0.0F, 12.0F, 0.0F, 0.0F } });
        map.put("sofa", new float[][] { { 1.0F, 6.0F, -1.0F, 0.0F }, { 15.0F, 6.0F, -1.0F, 0.0F } });
        map.put("dining_set", new float[][] { { -6.0F, 7.0F, 0.0F, 90.0F }, { 22.0F, 7.0F, 0.0F, -90.0F } });
        map.put("recreation_table", new float[][] { { -6.0F, 7.0F, 0.0F, 90.0F }, { 22.0F, 7.0F, 0.0F, -90.0F } });
        map.put("exercise_bench", new float[][] { { 0.0F, 9.0F, 0.0F, 0.0F } });
    }

    private static void slots0(Map<String, float[][]> map) {
        map.put(
            "shelving_unit",
            new float[][] {
                { -3.0F, 6.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { 8.0F, 6.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { 18.0F, 6.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { -3.0F, 15.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { 8.0F, 15.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { 18.0F, 15.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { -3.0F, 24.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { 8.0F, 24.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F },
                { 18.0F, 24.6F, 0.0F, 0.0F, 0.45F, 5.0F, 4.0F } }
        );
        map.put(
            "armory_locker",
            new float[][] {
                { -4.0F, 14.0F, 4.0F, 90.0F, 0.8F, 2.0F, 10.0F },
                { 0.0F, 14.0F, 4.0F, 90.0F, 0.8F, 2.0F, 10.0F },
                { 4.0F, 14.0F, 4.0F, 90.0F, 0.8F, 2.0F, 10.0F } }
        );
        map.put(
            "wall_shelf",
            new float[][] { { -3.5F, 10.8F, 5.0F, 0.0F, 0.35F, 3.0F, 3.0F }, { 3.5F, 10.8F, 5.0F, 0.0F, 0.35F, 3.0F, 3.0F } }
        );
        map.put(
            "specimen_shelf",
            new float[][] {
                { -3.5F, 5.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 2.5F, 5.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 8.5F, 5.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 14.5F, 5.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 19.5F, 5.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { -3.5F, 14.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 2.5F, 14.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 8.5F, 14.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 14.5F, 14.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 19.5F, 14.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { -3.5F, 23.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 2.5F, 23.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 8.5F, 23.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 14.5F, 23.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F },
                { 19.5F, 23.8F, -1.0F, 0.0F, 0.35F, 2.5F, 3.0F } }
        );
        map.put(
            "vertical_weapon_rack",
            new float[][] {
                { -6.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { -2.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 2.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 6.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F } }
        );
        map.put(
            "dual_weapon_rack",
            new float[][] {
                { -5.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 0.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 5.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 11.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 16.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F },
                { 21.0F, 15.0F, -1.0F, 90.0F, 0.85F, 2.0F, 10.0F } }
        );
        map.put(
            "wall_weapon_rack",
            new float[][] {
                { 0.0F, 5.0F, 3.0F, 0.0F, 0.8F, 7.0F, 3.0F },
                { 16.0F, 5.0F, 3.0F, 0.0F, 0.8F, 7.0F, 3.0F },
                { 0.0F, 11.0F, 3.0F, 0.0F, 0.8F, 7.0F, 3.0F },
                { 16.0F, 11.0F, 3.0F, 0.0F, 0.8F, 7.0F, 3.0F } }
        );
        map.put(
            "modular_weapon_rack",
            new float[][] {
                { -3.0F, 8.0F, 0.0F, 90.0F, 0.55F, 3.0F, 7.0F },
                { 3.0F, 8.0F, 0.0F, 90.0F, 0.55F, 3.0F, 7.0F },
                { -3.0F, 23.0F, 0.0F, 90.0F, 0.55F, 3.0F, 7.0F },
                { 3.0F, 23.0F, 0.0F, 90.0F, 0.55F, 3.0F, 7.0F } }
        );
        map.put(
            "armory_display_case",
            new float[][] { { 8.0F, 12.0F, 3.0F, 0.0F, 1.35F, 14.0F, 4.0F }, { 8.0F, 21.0F, 3.0F, 0.0F, 1.35F, 14.0F, 4.0F } }
        );
        map.put(
            "ammo_gear_shelf",
            new float[][] {
                { -3.0F, 6.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 4.0F, 6.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 11.0F, 6.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 18.0F, 6.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { -3.0F, 16.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 4.0F, 16.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 11.0F, 16.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 18.0F, 16.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { -3.0F, 26.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 4.0F, 26.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 11.0F, 26.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F },
                { 18.0F, 26.2F, -1.0F, 0.0F, 0.4F, 3.0F, 4.0F } }
        );
    }
}
