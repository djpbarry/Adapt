/*
 * Copyright (C) 2018 David Barry <david.barry at crick dot ac dot uk>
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
package net.calm.adapt.output;

import ij.IJ;
import ij.ImageStack;
import ij.gui.PointRoi;
import net.calm.adapt.ui.ProgressMonitor;
import net.calm.iaclasslibrary.Cell.CellData;
import net.calm.iaclasslibrary.IO.BioFormats.BioFormatsImg;
import net.calm.iaclasslibrary.IO.BioFormats.LocationAgnosticBioFormatsImg;
import net.calm.iaclasslibrary.Process.MultiThreadedProcess;
import net.calm.iaclasslibrary.Process.ProcessParams;
import net.calm.iaclasslibrary.UserVariables.UserVariables;
import net.calm.iaclasslibrary.UtilClasses.GenUtils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

public class MultiThreadedOutputGenerator extends MultiThreadedProcess {

    private ArrayList<CellData> cellData;
    String parDir;
    boolean protMode;
    UserVariables uv;
    File childDir;
    ImageStack sigStack;
    ImageStack cytoStack;
    File directory;
    PointRoi roi;
    private final ArrayList<ArrayList<ArrayList<Double>>> fluorData;
    private final CellTableAccumulator accumulator;
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private ProgressMonitor monitor;

    public MultiThreadedOutputGenerator() {
        this(null, null, null, false, null, null, null, null, null, null);
    }

    public void setup(BioFormatsImg img, Properties props, String[] propLabels) {

    }

    public MultiThreadedOutputGenerator(ExecutorService exec, ArrayList<CellData> cellData,
            String parDir, boolean protMode, UserVariables uv, File childDir, ImageStack sigStack,
            ImageStack cytoStack, File directory, PointRoi roi) {
        super(null);
        this.cellData = cellData;
        this.parDir = parDir;
        this.protMode = protMode;
        this.uv = uv;
        this.childDir = childDir;
        this.sigStack = sigStack;
        this.cytoStack = cytoStack;
        this.directory = directory;
        this.roi = roi;
        this.fluorData = new ArrayList();
        this.accumulator = new CellTableAccumulator(cellData == null ? 0 : cellData.size());
    }

    @Override
    public void run() {
        IJ.log("Building individual cell outputs...");
        this.exec = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        monitor = new ProgressMonitor("ADAPT", "Building cell outputs...", () -> cancelled.set(true));
        double minLength = protMode ? uv.getBlebLenThresh() : uv.getMinLength();
        int total = 0;
        for (int index = 0; index < cellData.size(); index++) {
            if (cellData.get(index).getLength() > minLength) {
                total++;
            }
        }
        monitor.setTotal(total);
        monitor.show();
        for (int index = 0; index < cellData.size(); index++) {
            if (cancelled.get()) {
                break;
            }
            int length = cellData.get(index).getLength();
            fluorData.add(new ArrayList());
            if (length > minLength) {
                childDir = GenUtils.createDirectory(String.format("%s%scell_%03d", parDir, File.separator, index), false);
                exec.submit(new RunnableOutputGenerator(cellData, parDir,
                        protMode, uv, childDir, sigStack,
                        cytoStack, index, length, directory, roi, fluorData.get(index), accumulator, monitor));
            }
        }
        terminate("Error generating outputs.");
        if (!cancelled.get()) {
            try {
                accumulator.save(new File(new File(parDir).getParentFile(), "tables"));
            } catch (IOException e) {
                IJ.log("Failed to write merged cell tables: " + e.getMessage());
            }
        }
        monitor.close();
        IJ.log(cancelled.get() ? "\nOutput generation cancelled.\n" : "\nAll cells done.\n");
    }

    public boolean isCancelled() {
        return cancelled.get();
    }

    public ArrayList<ArrayList<ArrayList<Double>>> getFluorData() {
        return fluorData;
    }

    @Override
    protected MultiThreadedOutputGenerator copy() {
        return new MultiThreadedOutputGenerator();
    }

    /**
     * No-op: this generator is configured through its constructor, not
     * {@link ProcessParams}.
     */
    @Override
    public void setup(BioFormatsImg img, ProcessParams params) {

    }

    public void setup(LocationAgnosticBioFormatsImg var1, Properties var2, String[] var3){

    }
}
