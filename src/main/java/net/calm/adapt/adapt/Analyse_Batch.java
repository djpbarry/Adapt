/*
 * Copyright (C) 2014 David Barry <david.barry at cancer.org.uk>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.calm.adapt.adapt;

import ij.IJ;
import ij.ImagePlus;
import ij.ImageStack;
import ij.Macro;
import ij.gui.PointRoi;
import net.calm.adapt.ui.GUI;
import net.calm.iaclasslibrary.UserVariables.UserVariables;
import net.calm.iaclasslibrary.UtilClasses.Utilities;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.*;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Properties;

/**
 *
 */
public class Analyse_Batch extends Analyse_Movie {

    private boolean showGUI = true, mono = false;
    private File c1Directory, c2Directory;
    private File[] cytoImageFiles, sigImageFiles;
    private int cytoSize, sigSize;
//

    public Analyse_Batch() {
        super();
    }

    public Analyse_Batch(boolean showGUI, boolean mono, File c1Directory, File c2Directory, UserVariables uv) {
        super();
        this.showGUI = showGUI;
        this.mono = mono;
        this.c1Directory = c1Directory;
        this.c2Directory = c2Directory;
        this.uv = uv;
    }

    public void run(String arg) {
        String version = null;
        try {
            final Properties properties = new Properties();
            properties.load(this.getClass().getClassLoader().getResourceAsStream("project.properties"));
            version = properties.getProperty("version");
        } catch (IOException e) {
            IJ.log("Failed to read version from project.properties.");
            version = "unknown";
        }
        TITLE = TITLE + "_v" + version;
        batchMode = true;
        String macroOptions = Macro.getOptions();
        String macroArg = (macroOptions != null && !macroOptions.trim().isEmpty()) ? macroOptions : arg;
        MacroArguments macroArgs = MacroArguments.parse(macroArg);
        if (!macroArgs.isEmpty()) {
            runBatchMacro(macroArgs);
            return;
        }
        try {
            if (c1Directory == null) {
                directory = Utilities.getFolder(directory, "Select directory for reference channel", true);
                if (directory == null) {
                    return;
                }
            } else {
                directory = c1Directory;
            }
            cytoImageFiles = directory.listFiles(); // Obtain file list
            if (c2Directory == null && !mono) {
                c2Directory = Utilities.getFolder(directory, "Select directory for second channel", false);
            }
            directory = new File(directory.getAbsolutePath() + delimiter + "..");
        } catch (Exception e) {
            IJ.log("Failed to locate image directories: " + e.getMessage());
            return;
        }
        cytoSize = cytoImageFiles.length;
        sigSize = 0;
        if (c2Directory != null) {
            sigImageFiles = c2Directory.listFiles();
            sigSize = sigImageFiles.length;
        }
        Arrays.sort(cytoImageFiles);
        if (sigImageFiles != null) {
            Arrays.sort(sigImageFiles);
        }
        if (showGUI) {
            showGUI = false;
            if (cytoSize == 0 || !prepareBatchStacks(0)) {
                IJ.error("No images found.");
                return;
            }
            GUI gui = new GUI(null, false, TITLE, stacks, roi, null, null);
            gui.setOnRun(() -> {
                uv = gui.getUv();
                props = gui.getProperties();
                new Thread(this::runBatch).start();
            });
            gui.setVisible(true);
            return;
        }
        runBatch();
    }

    private boolean prepareBatchStacks(int f) {
        ImagePlus cytoImp = new ImagePlus(cytoImageFiles[f].getAbsolutePath());
        ImageStack cytoStack = cytoImp.getImageStack();
        roi = (PointRoi) cytoImp.getRoi();
        if (cytoStack == null || cytoStack.getSize() == 0) {
            return false;
        }
        ImageStack sigStack;
        if (cytoSize == sigSize) {
            ImagePlus sigImp = new ImagePlus(sigImageFiles[f].getAbsolutePath());
            sigStack = sigImp.getImageStack();
        } else {
            sigStack = null;
        }
        stacks[0] = cytoStack;
        stacks[1] = sigStack;
        return true;
    }

    /**
     * Runs a batch analysis headlessly from a macro. The {@code arg} string must
     * contain {@code params=} (path to a params.json preset), {@code cytodir=}
     * (reference-channel directory) and {@code output=} (output directory);
     * {@code sigdir=} optionally supplies a second-channel directory.
     */
    private void runBatchMacro(MacroArguments args) {
        String paramsPath = args.get("params");
        if (paramsPath == null) {
            IJ.error("Macro mode requires a 'params=' path to a params.json preset.");
            return;
        }
        uv = new UserVariables();
        if (!readParams(uv, new File(paramsPath))) {
            IJ.error("Failed to load parameters from " + paramsPath + ".");
            return;
        }
        if (!ParameterValidator.validate(uv)) {
            return;
        }
        props = ParameterProperties.fromUserVariables(uv);
        String cytoDir = args.get("cytodir");
        if (cytoDir == null) {
            IJ.error("Macro mode requires a 'cytodir=' directory.");
            return;
        }
        String output = args.get("output");
        if (output == null) {
            IJ.error("Macro mode requires an 'output=' directory.");
            return;
        }
        c1Directory = new File(cytoDir);
        String sigDir = args.get("sigdir");
        c2Directory = sigDir == null ? null : new File(sigDir);
        mono = c2Directory == null;
        directory = new File(output);
        try {
            cytoImageFiles = c1Directory.listFiles();
            if (cytoImageFiles == null || cytoImageFiles.length == 0) {
                IJ.error("No images found in cytosol directory.");
                return;
            }
            cytoSize = cytoImageFiles.length;
            sigSize = 0;
            if (c2Directory != null) {
                sigImageFiles = c2Directory.listFiles();
                if (sigImageFiles != null) {
                    sigSize = sigImageFiles.length;
                }
            }
        } catch (Exception e) {
            IJ.log("Failed to locate image directories: " + e.getMessage());
            return;
        }
        Arrays.sort(cytoImageFiles);
        if (sigImageFiles != null) {
            Arrays.sort(sigImageFiles);
        }
        runBatch();
    }

    private void runBatch() {
        for (int f = 0; f < cytoSize; f++) {
            if (cancelled) {
                break;
            }
            if (!prepareBatchStacks(f)) {
                continue;
            }
            startTime = LocalDateTime.now();
            try {
                analyse(cytoImageFiles[f].getName());
            } catch (Exception e) {
                IJ.log("Failed to analyse " + cytoImageFiles[f].getName() + ": " + e.getMessage());
            }
        }
        IJ.showStatus(cancelled ? TITLE + " cancelled." : TITLE + " done.");
    }

    private static final int PARAMS_SCHEMA_VERSION = 1;

    public static boolean readParams(UserVariables uv, File input) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            applyParams(uv, mapper.readTree(input));
            return true;
        } catch (Exception e) {
            IJ.log("Error reading parameter file: " + e.getMessage());
            return false;
        }
    }

    public static boolean writeParams(UserVariables uv, File output) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            ObjectNode root = mapper.createObjectNode();
            root.put("version", PARAMS_SCHEMA_VERSION);
            root.put("autoThreshold", uv.isAutoThreshold());
            root.put("threshMethod", uv.getThreshMethod());
            root.put("greyThresh", uv.getGreyThresh());
            root.put("spatialRes", uv.getSpatialRes());
            root.put("timeRes", uv.getTimeRes());
            root.put("erosion", uv.getErosion());
            root.put("spatFiltRad", uv.getSpatFiltRad());
            root.put("tempFiltRad", uv.getTempFiltRad());
            root.put("gaussRad", uv.getGaussRad());
            root.put("genVis", uv.isGenVis());
            root.put("getMorph", uv.isGetMorph());
            root.put("analyseProtrusions", uv.isAnalyseProtrusions());
            root.put("blebDetect", uv.isBlebDetect());
            root.put("curveRange", uv.getCurveRange());
            root.put("minCurveThresh", uv.getMinCurveThresh());
            root.put("blebLenThresh", uv.getBlebLenThresh());
            root.put("blebDurThresh", uv.getBlebDurThresh());
            root.put("cutOffTime", uv.getCutOffTime());
            root.put("cortexDepth", uv.getCortexDepth());
            root.put("useSigThresh", uv.isUseSigThresh());
            root.put("sigThreshFact", uv.getSigThreshFact());
            root.put("sigRecoveryThresh", uv.getSigRecoveryThresh());
            root.put("minLength", uv.getMinLength());
            root.put("filoSizeMax", uv.getFiloSizeMax());
            root.put("getFluorDist", uv.isGetFluorDist());
            root.put("morphSizeMin", uv.getMorphSizeMin());
            root.put("visLineWidth", uv.getVisLineWidth());
            root.put("displayPlots", uv.isDisplayPlots());
            root.put("filoSizeMin", uv.getFiloSizeMin());
            mapper.writerWithDefaultPrettyPrinter().writeValue(output, root);
            return true;
        } catch (Exception e) {
            IJ.log("Error writing parameter file: " + e.getMessage());
            return false;
        }
    }

    static void applyParams(UserVariables uv, JsonNode root) {
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException("Parameter file must be a JSON object.");
        }
        int version = root.path("version").asInt(-1);
        if (version != PARAMS_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported parameter schema version " + version
                    + " (expected " + PARAMS_SCHEMA_VERSION
                    + "). Old positional-CSV parameter files are no longer supported.");
        }
        uv.setAutoThreshold(reqBool(root, "autoThreshold"));
        uv.setThreshMethod(reqText(root, "threshMethod"));
        uv.setGreyThresh(reqDouble(root, "greyThresh"));
        uv.setSpatialRes(reqDouble(root, "spatialRes"));
        uv.setTimeRes(reqDouble(root, "timeRes"));
        uv.setErosion(reqInt(root, "erosion"));
        uv.setSpatFiltRad(reqDouble(root, "spatFiltRad"));
        uv.setTempFiltRad(reqDouble(root, "tempFiltRad"));
        uv.setGaussRad(reqDouble(root, "gaussRad"));
        uv.setGenVis(reqBool(root, "genVis"));
        uv.setGetMorph(reqBool(root, "getMorph"));
        uv.setAnalyseProtrusions(reqBool(root, "analyseProtrusions"));
        uv.setBlebDetect(reqBool(root, "blebDetect"));
        uv.setCurveRange(reqInt(root, "curveRange"));
        uv.setMinCurveThresh(reqDouble(root, "minCurveThresh"));
        uv.setBlebLenThresh(reqDouble(root, "blebLenThresh"));
        uv.setBlebDurThresh(reqDouble(root, "blebDurThresh"));
        uv.setCutOffTime(reqDouble(root, "cutOffTime"));
        uv.setCortexDepth(reqDouble(root, "cortexDepth"));
        uv.setUseSigThresh(reqBool(root, "useSigThresh"));
        uv.setSigThreshFact(reqDouble(root, "sigThreshFact"));
        uv.setSigRecoveryThresh(reqDouble(root, "sigRecoveryThresh"));
        uv.setMinLength(reqInt(root, "minLength"));
        uv.setFiloSizeMax(reqDouble(root, "filoSizeMax"));
        uv.setGetFluorDist(reqBool(root, "getFluorDist"));
        uv.setMorphSizeMin(reqDouble(root, "morphSizeMin"));
        // Optional GUI-only fields (added without a schema version bump).
        if (root.has("visLineWidth")) {
            uv.setVisLineWidth(reqInt(root, "visLineWidth"));
        }
        if (root.has("displayPlots")) {
            uv.setDisplayPlots(reqBool(root, "displayPlots"));
        }
        if (root.has("filoSizeMin")) {
            uv.setFiloSizeMin(reqDouble(root, "filoSizeMin"));
        }
    }

    private static boolean reqBool(JsonNode root, String name) {
        JsonNode n = root.get(name);
        if (n == null || !n.isBoolean()) {
            throw new IllegalArgumentException("Missing or invalid boolean field '" + name + "'.");
        }
        return n.booleanValue();
    }

    private static int reqInt(JsonNode root, String name) {
        JsonNode n = root.get(name);
        if (n == null || !n.isIntegralNumber()) {
            throw new IllegalArgumentException("Missing or invalid integer field '" + name + "'.");
        }
        return n.intValue();
    }

    private static double reqDouble(JsonNode root, String name) {
        JsonNode n = root.get(name);
        if (n == null || !n.isNumber()) {
            throw new IllegalArgumentException("Missing or invalid numeric field '" + name + "'.");
        }
        return n.doubleValue();
    }

    private static String reqText(JsonNode root, String name) {
        JsonNode n = root.get(name);
        if (n == null || !n.isTextual()) {
            throw new IllegalArgumentException("Missing or invalid string field '" + name + "'.");
        }
        return n.textValue();
    }

}
