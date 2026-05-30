package org.flexdock.util;

import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.LayoutManager;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.WeakHashMap;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;

/**
 * Java 26 compatibility override for the legacy FlexDock RootWindow helper.
 *
 * <p>The upstream 1.3 implementation links directly against
 * {@code javax.swing.JApplet}, which no longer exists on modern JDKs. Keeping
 * the same public API here allows the application classes to override the jar
 * version from the classpath while preserving FlexDock behaviour.</p>
 */
public class RootWindow {
    public static final Integer DEFAULT_MAXED_LAYER =
            Integer.valueOf(JLayeredPane.PALETTE_LAYER.intValue() - 10);

    private static final Map<Component, RootWindow> MAP_BY_ROOT_CONTAINER = new WeakHashMap<>();

    private WeakReference<Component> root;
    private Integer maximizationLayer;
    private LayoutManager maxedLayout;
    private final HashMap<Object, Object> clientProperties;

    public static RootWindow getRootContainer(Component component) {
        Component root = getRoot(component);
        if (!isValidRootContainer(root)) {
            return null;
        }

        RootWindow wrapper = MAP_BY_ROOT_CONTAINER.get(root);
        if (wrapper == null) {
            wrapper = new RootWindow(root);
            MAP_BY_ROOT_CONTAINER.put(root, wrapper);
        }
        if (wrapper.getRootContainer() != root) {
            wrapper.setRootContainer(root);
        }
        return wrapper;
    }

    public static boolean isValidRootContainer(Component component) {
        if (component == null) {
            return false;
        }
        return component instanceof JFrame
                || isLegacyApplet(component)
                || component instanceof JWindow
                || component instanceof JDialog;
    }

    public static RootWindow[] getVisibleWindows() {
        Frame[] frames = Frame.getFrames();
        HashSet<RootWindow> windows = new HashSet<>(frames.length);
        for (Frame frame : frames) {
            populateWindowList(new RootWindow(frame), windows, true);
        }
        return windows.toArray(new RootWindow[0]);
    }

    protected RootWindow(Component component) {
        setMaximizationLayer(DEFAULT_MAXED_LAYER);
        setRootContainer(component);
        this.clientProperties = new HashMap<>();
    }

    public Container getContentPane() {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            return rpc.getContentPane();
        }
        return null;
    }

    public Component getGlassPane() {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            return rpc.getGlassPane();
        }
        return null;
    }

    public JLayeredPane getLayeredPane() {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            return rpc.getLayeredPane();
        }
        return null;
    }

    public Point getLocationOnScreen() {
        return getRootContainer().getLocationOnScreen();
    }

    public Integer getMaximizationLayer() {
        return maximizationLayer;
    }

    public LayoutManager getMaximizedLayout() {
        return maxedLayout;
    }

    public Component getRootContainer() {
        return root == null ? null : root.get();
    }

    public JRootPane getRootPane() {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            return rpc.getRootPane();
        }
        return null;
    }

    public void revalidateContentPane() {
        Container contentPane = getContentPane();
        if (contentPane instanceof JComponent) {
            contentPane.revalidate();
        }
    }

    public void setContentPane(Container contentPane) {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            rpc.setContentPane(contentPane);
        }
    }

    public void setGlassPane(Component glassPane) {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            rpc.setGlassPane(glassPane);
        }
    }

    public void setLayeredPane(JLayeredPane layeredPane) {
        Component component = getRootContainer();
        if (component instanceof javax.swing.RootPaneContainer rpc) {
            rpc.setLayeredPane(layeredPane);
        }
    }

    public Window[] getOwnedWindows() {
        Component component = getRootContainer();
        if (component instanceof Window window) {
            return window.getOwnedWindows();
        }
        return new Window[0];
    }

    public void setMaximizationLayer(Integer layer) {
        maximizationLayer = layer == null ? DEFAULT_MAXED_LAYER : layer;
    }

    public void setMaximizedLayout(LayoutManager layout) {
        maxedLayout = layout;
    }

    protected void setRootContainer(Component component) {
        root = new WeakReference<>(component);
    }

    public void updateComponentTreeUI() {
        SwingUtilities.updateComponentTreeUI(getRootContainer());
        pack();
    }

    public void pack() {
        Component component = getRootContainer();
        if (component instanceof Window window) {
            window.pack();
        }
    }

    public void toFront() {
        Component component = getRootContainer();
        if (component instanceof Window window) {
            window.toFront();
        }
    }

    public boolean isActive() {
        Component component = getRootContainer();
        if (component instanceof Window window) {
            return window.isActive();
        }
        return false;
    }

    public Window getOwner() {
        Component component = getRootContainer();
        if (component instanceof Window window) {
            return window.getOwner();
        }
        return null;
    }

    public Rectangle getBounds() {
        return getRootContainer().getBounds();
    }

    public void putClientProperty(Object key, Object value) {
        if (key == null) {
            return;
        }
        if (value == null) {
            clientProperties.remove(key);
        } else {
            clientProperties.put(key, value);
        }
    }

    public Object getClientProperty(Object key) {
        return key == null ? null : clientProperties.get(key);
    }

    private static Component getRoot(Component component) {
        if (component == null) {
            return null;
        }
        if (isValidRootContainer(component)) {
            return component;
        }
        Container current = component.getParent();
        while (current != null && !isValidRootContainer(current)) {
            current = current.getParent();
        }
        return current;
    }

    private static void populateWindowList(RootWindow rootWindow, HashSet<RootWindow> windows, boolean visibleOnly) {
        if (rootWindow == null) {
            return;
        }
        Component component = rootWindow.getRootContainer();
        if (component == null) {
            return;
        }
        if (!visibleOnly || component.isVisible()) {
            windows.add(rootWindow);
        }
        for (Window child : rootWindow.getOwnedWindows()) {
            if (child == null) {
                continue;
            }
            populateWindowList(new RootWindow(child), windows, visibleOnly);
        }
    }

    private static boolean isLegacyApplet(Component component) {
        return "javax.swing.JApplet".equals(component.getClass().getName());
    }
}
