/**
 * Title:        efa - elektronisches Fahrtenbuch für Ruderer
 * Copyright:    Copyright (c) 2001-2011 by Nicolas Michael
 * Website:      http://efa.nmichael.de/
 * License:      GNU General Public License v2
 *
 * @author Nicolas Michael
 * @version 2
 */
package de.nmichael.efa.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Frame;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.RootPaneContainer;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import javax.swing.event.HyperlinkEvent;

import de.nmichael.efa.Daten;
import de.nmichael.efa.core.config.EfaConfig;
import de.nmichael.efa.core.items.ItemTypeLabel;
import de.nmichael.efa.core.items.ItemTypeLabelHeader;
import de.nmichael.efa.gui.util.RoundedBorder;
import de.nmichael.efa.gui.util.RoundedLineBorder;
import de.nmichael.efa.util.Logger;

/**
 * This class provides common code to create GUI Elements like Headers, Hints and Descriptions. 
 */
public class EfaGuiUtils {
	

	public static final String MENU_SEPARATOR = "---------";
	private static Object desktopHints;
	public static final Pattern HTML_TAG = Pattern.compile("<[^\\P{Graph}>]+(?: [^\\P{Graph}>]*)*>");
	
	public static ItemTypeLabel createHint(String uniqueName, int type, String category, String caption, int gridWidth,
			int padBefore, int padAfter) {
		//if caption starts with html, do not have a blank as a prefix as this will disable html rendering.
		String newCaption=(caption==null ? "" : (caption.startsWith("<html>") ? caption : " "+caption));
		
		ItemTypeLabel item = (ItemTypeLabel) EfaGuiUtils.createDescription(uniqueName, type, category, newCaption, gridWidth,
				padBefore, padAfter);
    	item.setStoreItem(false);//hint for other elements not to store this item (to efaconfig for instance)
		item.setImage(ImagesAndIcons.getIcon(ImagesAndIcons.IMAGE_INFO));
		item.setImagePosition(SwingConstants.TRAILING); // info icon should be first, the text trailing.
		item.setBackgroundColor(EfaConfig.hintBackgroundColor);
		item.setBorder(new RoundedBorder(EfaConfig.hintBorderColor));
		item.setHorizontalAlignment(SwingConstants.LEFT);
		item.setRoundShape(true);
		return item;
	}	
	
	// creates a multi-line hint, the captions provided as an string array. Each caption has a single line.
	public static ItemTypeLabel createHint(String uniqueName, int type, String category, String[] captions, int gridWidth,
			int padBefore, int padAfter) {
		
		String resultCaption="<html>";
		for(int i=0;i<captions.length; i++) {
			resultCaption+=captions[i];
			if (captions.length>1 && i<captions.length-1) {
				resultCaption+="<br>";
			}
		}
		resultCaption+="</html>";
		return createHint(uniqueName,type,category,resultCaption,gridWidth,padBefore,padAfter);
	}

	public static ItemTypeLabel createHintWordWrap(String uniqueName, int type, String category, String caption, int gridWidth,
			int padBefore, int padAfter, int maxPixelWidth) {
		
		JLabel x = new JLabel();
		FontMetrics myFontMetrics = x.getFontMetrics(x.getFont());

        List<String> captions = splitStringByWidth(caption, maxPixelWidth, myFontMetrics);
        String[] a = captions.toArray(new String[0]);
        return createHint(uniqueName, type, category, a, gridWidth, padBefore, padAfter);
	}

	/**
	 * Word-wraps the given plain text at the specified maximum pixel width (using
	 * the default JLabel font metrics) and returns it as an HTML string with
	 * explicit {@code <br>} line breaks, exactly the way {@link #createHintWordWrap}
	 * formats its caption internally. This is useful when a hint's text needs to
	 * be updated later at runtime (e.g. via {@code ItemTypeLabel.setDescription}),
	 * since simply assigning the raw text would skip the word-wrapping entirely.
	 *
	 * @param caption      the plain (unwrapped) text to format, may be {@code null}
	 * @param maxPixelWidth the maximum line width in pixels, should match the width
	 *                      used when the label was originally created
	 * @return an HTML string ("<html>...</html>") with the text word-wrapped into
	 *         multiple lines, or an empty HTML string if caption is {@code null}/empty
	 */
	public static String wrapCaptionAsHtml(String caption, int maxPixelWidth) {
		JLabel x = new JLabel();
		FontMetrics myFontMetrics = x.getFontMetrics(x.getFont());

		List<String> captions = splitStringByWidth(caption, maxPixelWidth, myFontMetrics);
		StringBuilder resultCaption = new StringBuilder("<html>");
		for (int i = 0; i < captions.size(); i++) {
			resultCaption.append(captions.get(i));
			if (captions.size() > 1 && i < captions.size() - 1) {
				resultCaption.append("<br>");
			}
		}
		resultCaption.append("</html>");
		return resultCaption.toString();
	}
	
	// Splits a string word-wise into lines. Wordwrap when the next word does not fit into maxWidth pixels.
	// An explicit newline (\n) in the text always starts a new line.
	/**
	 * Splits a string into lines based on the specified maximum width in pixels.
	 * The splitting is done word-wise, and explicit newline characters in the text are respected.
	 *
	 * @param text        The input string to be split.
	 * @param maxWidth    The maximum width in pixels for each line.
	 * @param fontMetrics The FontMetrics object used to measure the width of the text.
	 * @return A list of strings, where each string represents a line that fits within the specified width.
	 */
	private static List<String> splitStringByWidth(String text, int maxWidth, FontMetrics fontMetrics) {
	    List<String> lines = new ArrayList<>();
	    if (text == null || text.isEmpty()) {
	        return lines;
	    }

	    // Zuerst an expliziten Zeilenumbrüchen trennen (-1: leere Abschnitte am Ende bleiben erhalten)
	    for (String paragraph : text.split("\\r?\\n", -1)) {
	        StringBuilder currentLine = new StringBuilder();

	        for (String word : paragraph.trim().split("\\s+")) {
	            if (word.isEmpty()) {
	                continue;
	            }
	            String testLine = currentLine.length() == 0 ? word : currentLine + " " + word;
	            int lineWidth = fontMetrics.stringWidth(testLine);

	            if (lineWidth > maxWidth) {
	                if (currentLine.length() > 0) {
	                    lines.add(currentLine.toString());
	                    currentLine = new StringBuilder(word);
	                } else {
	                    // einzelnes Wort passt nicht in eine Linie - als eigene Linie hinzufügen
	                    lines.add(word);
	                    currentLine = new StringBuilder();
	                }
	            } else {
	                if (currentLine.length() == 0) {
	                    currentLine.append(word);
	                } else {
	                    currentLine.append(" ").append(word);
	                }
	            }
	        }

	        if (currentLine.length() > 0) {
	            lines.add(currentLine.toString());
	        } else {
	            // Leerer Abschnitt (z. B. zwei aufeinanderfolgende \n): leere Zeile erhalten
	            lines.add("");
	        }
	    }
	    return lines;
	}

	/**
	 * Adds a description item in an efa GUI. This description value is not safed
	 * within efaConfig. There is no word-wrap for the caption.
	 * 
	 * This is similar to @see addHeader(), but the element does not get a
	 * highlighted background.
	 * 
	 * @param uniqueName Unique name of the element (as for all of efaConfig
	 *                   elements need unique names)
	 * @param type       TYPE_PUBLIC, TYPE_EXPERT, TYPE_INTERNAL
	 * @param category   Category in which the description is placed
	 * @param caption    Caption
	 * @param gridWidth  How many GridBagLayout cells shall this description be placed in?
	 * @param padBefore  Vertical space in pixels before this item
	 * @param padAfter	 Vertical space in pixals after this item
	 */
	public static ItemTypeLabel createDescription(String uniqueName, int type, String category, String caption, int gridWidth,
			int padBefore, int padAfter) {
		// ensure that the description value does not get saved in efaConfig file by
		// adding a special prefix
		ItemTypeLabel item = new ItemTypeLabel(EfaConfig.NOT_STORED_ITEM_PREFIX + uniqueName, type, category, caption);
    	item.setStoreItem(false);//hint for other elements not to store this item (to efaconfig for instance)
		item.setPadding(0, 0, padBefore, padAfter);
		item.setFieldGrid(gridWidth, GridBagConstraints.EAST, GridBagConstraints.HORIZONTAL);
		return item;
	}	

    /**
     * Adds a header item in an efa widget config. This header value is not safed within efaConfig.
     * There is no word-wrap for the caption.
     * 
     * The header automatically gets a blue background and white text color; this cannot be configured
     * as efaConfig cannot refer to its own settings when calling the constructor.
     * 
     * @param uniqueName Unique name of the element (as for all of efaConfig elements need unique names)
     * @param type TYPE_PUBLIC, TYPE_EXPERT, TYPE_INTERNAL
     * @param category Category in which the header is placed
     * @param caption Caption
     * @param gridWidth How many GridBagLayout cells shall this header be placed in?
     */
    public static ItemTypeLabelHeader createHeader(String uniqueName, int type, String category, String caption, int gridWidth) {
    	ItemTypeLabelHeader item = new ItemTypeLabelHeader(EfaConfig.NOT_STORED_ITEM_PREFIX + uniqueName, type, category, " "+caption);
    	item.setStoreItem(false);//hint for other elements not to store this item (to efaconfig for instance)
        item.setPadding(0, 0, 10, 10);
        item.setFieldGrid(gridWidth,GridBagConstraints.EAST, GridBagConstraints.BOTH);
        return item;
    }	
    
    public static Image getEfaMainIcon() {
        return ImagesAndIcons.getIcon(ImagesAndIcons.IMAGE_EFA_ICON).getImage();
    }
    
	/**
	 * addHyperLinkAction
	 * 
	 * Reacts to clicks on hyperlinks in the htmlPane.
	 * If a standard webbrowser is defined in efaconfig -> common -> external programs,
	 * this standard webbrowser is used. If not, the standard system webbrowser is used.
	 * if an error occurrs, the internal webbrowser is used.
	 */
	public static void addHyperlinkAction(JEditorPane htmlPane) {
		htmlPane.addHyperlinkListener(e -> {
            if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
            	Cursor old;
            	old = htmlPane.getCursor();
            	htmlPane.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
            	String urlString;
            	try {
            		urlString = e.getURL().toURI().toString();
            	} catch (Exception eURLExcept) {
            		Logger.log(eURLExcept);
            		return;
            	}
            	
                try {
                	String theBrowserValue = Daten.efaConfig.getValueBrowser().trim();
                	String theBrowser = (theBrowserValue!=null ? theBrowserValue.trim() : null);
                	if (theBrowser!=null && theBrowser.length()>0) {
                		// use internal browser, if browser config says "INTERN", otherwise start to run the external browser
                		if (theBrowser.equalsIgnoreCase(BrowserDialog.INTERNAL_BROWSER)) {
                			BrowserDialog.openInternalBrowser(null, urlString);
                		} else {
                			BrowserDialog.openExternalBrowser(null, urlString);               			
                		}
                	} else {
                		//else use standard System function to run a browser.
                		Desktop.getDesktop().browse(e.getURL().toURI());
                	}
                } catch (IOException eIO) {
            		try {
            			BrowserDialog.openInternalBrowser(null, urlString);
            		} catch (Exception eOther){
            			Logger.log(eOther);
            		}
                } catch (UnsupportedOperationException eUOP) {
            		try {
            			BrowserDialog.openInternalBrowser(null, urlString);
            		} catch (Exception eOther){
            			Logger.log(eOther);
            		}
                }
                catch (Exception ex) {
        			Logger.log(ex);
                }
                htmlPane.setCursor(old);
            }
        });
	}

	/**
	 * Adds a focusGained event listener on any component on the component and all it's children.
	 * Which scrolls the focused element into view, if it is on a Scrollpane.
	 * @param root Root component
	 */
	public static void enableAutoScrollOnFocus(Component root) {
	    if (root instanceof JComponent) {
	        final JComponent jc = (JComponent) root;

	        jc.addFocusListener(new FocusAdapter() {
	            @Override
	            public void focusGained(FocusEvent e) {
	                SwingUtilities.invokeLater(new Runnable() {
	                    @Override
	                    public void run() {
	                    	scrollToVisible(jc);
	                    }
	                });
	            }
	        });
	    }

	    if (root instanceof Container) {
	        Container container = (Container) root;
	        for (Component child : container.getComponents()) {
	            enableAutoScrollOnFocus(child);
	        }
	    }
	}
	
	/**
	 * If the component is on a ScrollPane, scroll the component into the visible view.
	 * Also works on nested Tabbedpanes and Scrollpanes like in efaConfigDialog.
	 * @param comp
	 */
	public static void scrollToVisible(JComponent comp) {
	    JScrollPane scrollPane = findScrollPane(comp);
	    if (scrollPane == null) return;

	    JViewport viewport = scrollPane.getViewport();

	    // Convert rect to the coordinates of the viewport
	    Rectangle rect = SwingUtilities.convertRectangle(
	            comp.getParent(),
	            comp.getBounds(),
	            viewport // viewport.getView() will not work correctly.
	            );

	    viewport.scrollRectToVisible(rect);
	}
	
	/**
	 * Get the parent ScrollPane the component is placed on. Searches for it recursively, parent by parent.
	 * @param c component
	 * @return Returns the parent Scrollpane, if one exists. Null otherwise
	 */
	private static JScrollPane findScrollPane(Component c) {
	    while (c != null) {
	        if (c instanceof JScrollPane) {
	        	return (JScrollPane) c;
	        } 
	        c = c.getParent();
	    }
	    return null;
	}

    public static Frame getParentFrameRecursive(BaseDialog base) {
    	if (base.getParentFrame()!=null) {
    		return base.getParentFrame();
    	} else if (base.getParentJDialog()!=null) {
    		if (base.getParentJDialog() instanceof BaseDialog) {
    			return getParentFrameRecursive((BaseDialog) base.getParentJDialog());
    		} else {
    			return null;
    		}
    	} else { 
    		return null;
    	}
    		
    }
    

    
    public static Dimension getTabPanelPreferredSize(int reduceHeight, BaseDialog base, int intendedMaxWidth, int intendedMaxHeight) {
		Dimension s = Toolkit.getDefaultToolkit().getScreenSize();
		
		Dimension efaBthsSize = null;
		Frame myParentFrame=EfaGuiUtils.getParentFrameRecursive(base);
		if (myParentFrame!=null) {
			efaBthsSize=myParentFrame.getSize();
		}
		
    	int maxDlgW=Daten.efaConfig.getValueMaxDialogWidth();
    	int maxDlgH=Daten.efaConfig.getValueMaxDialogHeight()-60;
    	
    	//no max size for dialogs set? have a look at configured maximum screen width/height
    	if (maxDlgW<=0) {
    		maxDlgW=Daten.efaConfig.getValueScreenWidth();
    	}
    	if (maxDlgH<=0) {
    		maxDlgH=Daten.efaConfig.getValueScreenHeight();
    	}
    	
    	if (maxDlgW<=0 && efaBthsSize!=null) {
    		maxDlgW = efaBthsSize.width-80;
    		if (maxDlgW<=0) {
				maxDlgW=s.width-80;
			}
 			maxDlgW=Math.min(maxDlgW,intendedMaxWidth);
    	}
    	if (maxDlgH<=0 && efaBthsSize!=null) {
    		maxDlgH = efaBthsSize.height-90;
    		if (maxDlgH<=0) {
    			maxDlgH=s.height-90;
    		}
    		maxDlgH=Math.min(maxDlgH,intendedMaxHeight);
    	}
    	
    	// No size configured for dialogs or even efaBths window? 
    	// then use screen height/width as base
    	maxDlgW=Math.min(s.width-80,intendedMaxWidth);

    	maxDlgH=Math.min(s.height-((1+1)*25), intendedMaxHeight);
    	
		return new Dimension(
				(int) Math.round(maxDlgW), 
				(int) Math.round(maxDlgH-reduceHeight));
    }
    
    public static int getSubCatCount(String strCategory) {
    	String[] subCats=strCategory.split(":");
    	return subCats.length;
    }
    
    
    public static void setStandardRenderingHints(Graphics2D g) {
        // Handle font aliasing hints.
    	if (desktopHints==null) {
            if (Daten.javaVersionInt >= 9) {
				// On Java 9 and above, we can rely on the desktop hints for optimal text rendering, which may include subpixel anti-aliasing if supported by the OS and font.
            	desktopHints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
            } // else desktophints remain null
    	}
	
        if (desktopHints!=null && desktopHints instanceof Map) {
			// Java 9+ has better font rendering and less bugs on aliasing, so we can rely on the desktop hints for optimal text rendering.

            // RenderingHints.KEY_TEXT_ANTIALIASING would enable standard aliasing without using 
            // the the operation system's special renderings like LCD Subpixel rendering. This would lead to thicker text, which may be desirable for some users, 
            // but it would look inconsistent with the rest of the Swing GUI. 
            // On Java9 and above, "awt.font.desktophints" is applied, which contains text antialiasing hints set by JVM and operating system. 
            
            @SuppressWarnings("unchecked")
            Map<Object,Object> hints = (Map<Object,Object>) desktopHints;
            for (Map.Entry<Object,Object> e : hints.entrySet()) {
                Object key = e.getKey();
                Object value = e.getValue();
                if (key instanceof RenderingHints.Key && value != null) {
                    g.setRenderingHint((RenderingHints.Key) key, value);
                }
            }
        } else {
			// For Java 8 and below, or if desktopHints could not be obtained, 
        	// we enable standard text antialiasing for better text quality, even if it may be a bit thicker. 
			// This is a tradeoff to avoid very bad font rendering on Java 8, especially on Windows.
			g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		}
        
        // For graphics, use standard aliasing for smooth shapes (round borders)
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
    }
    
    /**
     * Creates a {@link TitledBorder} whose decorative frame is a
     * {@link RoundedLineBorder} (8px corner arc) instead of the default
     * sharp-cornered line border, and whose title text is rendered in bold.
     *
     * @param title the border's title text
     * @return the rounded-corner titled border with a bold title
     */
    public static TitledBorder createRoundedTitledBorder(String title) {
        Color lineColor = UIManager.getColor("controlShadow");
        Border roundedLine = new RoundedLineBorder(lineColor != null ? lineColor : Color.GRAY);
        TitledBorder border = BorderFactory.createTitledBorder(roundedLine, title);
        Font titleFont = UIManager.getFont("TitledBorder.font");
        if (titleFont == null) {
            titleFont = new JLabel().getFont();
        }
        border.setTitleFont(titleFont.deriveFont(Font.BOLD));
        return border;
    }

	public static Color getUrlLabelColor() {
		return Color.BLUE;
	}
	
	/**
	 * Sets or resets the wait cursor (hourglass) on the parent dialog. Does nothing if parent is null.
	 * @param parent The parent dialog, can be null.
	 * @param wait true to show the wait cursor, false to restore the default cursor.
	 */
	public static void setWaitCursor(JDialog parent, boolean wait) {
		if (parent != null) {
			parent.setCursor(wait ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
		}
	}
	
	/**
	 * Sets or resets the wait cursor (hourglass) on the parent dialog. Does nothing if parent is null.
	 * @param parent The parent dialog, can be null.
	 * @param wait true to show the wait cursor, false to restore the default cursor.
	 */
	public static void setWaitCursor(Window parent, boolean wait) {
		if (parent != null) {
			parent.setCursor(wait ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
		}
	}
	
	/**
	 * Sets or resets the wait cursor (hourglass) on the parent dialog. Does nothing if parent is null.
	 * @param parent The parent frame, can be null.
	 * @param wait true to show the wait cursor, false to restore the default cursor.
	 */
	public static void setWaitCursor(JFrame parent, boolean wait) {
		if (parent != null) {
			parent.setCursor(wait ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());
		}
	}
	

    /**
     * Efa uses buttons which are filled with a color. 
     * Not all LookAndFeels support this natively. This method ensures that color-filled buttons 
     * are shown correctly in each standard LookAndFeel.
     * @param button
     */
    public static void handleButtonOpaqueForLookAndFeels(JButton button) {
        if (!Daten.lookAndFeel.endsWith(Daten.LAF_METAL) &&
        		!Daten.lookAndFeel.endsWith(Daten.LAF_WINDOWS_CLASSIC) && 
        		!Daten.isEfaFlatLafActive()) {
        	button.setContentAreaFilled(true);       
        }
    	
    	if (Daten.lookAndFeel.endsWith(Daten.LAF_WINDOWS)||Daten.lookAndFeel.endsWith(Daten.LAF_LINUX_GTK)) {
        	button.setBorderPainted(true);// leads to full display of the color on the button canvas
        	button.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        	button.setContentAreaFilled(false);   
        	button.setOpaque(true);
        }                	
    }    
    
    public static void handleTabbedPaneBackgroundColorForLookAndFeels() {
	    if ( Daten.efaConfig.getHeaderUseForTabbedPanes()==true &&		    
	    		(Daten.lookAndFeel.endsWith(Daten.LAF_METAL)||
	    		 Daten.lookAndFeel.endsWith(Daten.LAF_WINDOWS_CLASSIC))){
			UIManager.put("TabbedPane.selectedForeground", Daten.efaConfig.getHeaderForegroundColor());
		    UIManager.put("TabbedPane.selectedBackground", Daten.efaConfig.getHeaderBackgroundColor());
		    UIManager.put("TabbedPane.selected", Daten.efaConfig.getHeaderBackgroundColor());
	    }
	    if (Daten.lookAndFeel.endsWith(Daten.LAF_NIMBUS)) {
	    	//use orange focus color for Nimbus LAF
	    	UIManager.put("nimbusFocus", new Color(0xFF9900)); // orange
	    }
    }
	
    /**
     * Forces the given window to receive native keyboard focus from the window manager.
     *
     * Background: Swing's own focus bookkeeping (KeyboardFocusManager) can mark a component as
     * "focused" internally even though the underlying window never actually received keyboard
     * focus from the window manager / compositor. This has been observed on current Raspberry Pi OS
     * (Debian Trixie) using the Wayland compositor labwc via XWayland: after an automatic efa
     * restart, the new window is mapped and clickable, but never receives keyboard input, which
     * instead leaks to whatever window was focused before (e.g. a terminal running runefa.sh).
     *
     * The problem is most pronounced for undecorated and/or always-on-top windows (the "kiosk mode"
     * settings efaDirekt_fensterNichtVerschiebbar / efaDirekt_immerImVordergrund), since several
     * window managers apply different focus rules to such windows than to regular, decorated ones.
     *
     * @param window the window (e.g. the main efaBoathouse frame) that should receive focus
     */
    // Guards against re-entrant/overlapping invocations: the synthetic click fired below can itself
    // cause a windowLostFocus event on some other efa window (e.g. a second open dialog), which in
    // turn could call this method again and fire another click while the first one is still being
    // processed. Without this guard, two (or more) efa windows could end up "fighting" over focus in
    // a rapid back-and-forth. Since forceNativeFocus() is only ever expected to run on the EDT, a
    // plain (non-atomic) boolean is sufficient here - no concurrent EDT invocations can occur.
    private static boolean focusForcingInProgress = false;

    public static void forceNativeFocus(Window window) {
        if (window == null || focusForcingInProgress) {
            return;
        }
        // Standard ICCCM/EWMH way of asking the window manager to raise and focus a window.
        // Sufficient on most desktops (Windows, macOS, most X11 window managers).
        window.toFront();
        window.requestFocus();

        boolean isForceFocusEnabled = Daten.efaConfig != null 
        		&& Daten.efaConfig.getValueEfaDirekt_FokusInHauptfensterForcieren();

        if (isForceFocusEnabled) {
            focusForcingInProgress = true;
            try {
                forceFocusWithSyntheticClick(window);
            } finally {
                focusForcingInProgress = false;
            }
        }

    }

    /**
     * Performs the actual synthetic-click workaround used by {@link #forceNativeFocus(Window)}.
     * Extracted into its own method purely for readability.
     */
    private static void forceFocusWithSyntheticClick(Window window) {
        // Some wlroots-based Wayland compositors (e.g. labwc) only hand over keyboard focus
        // to a window once the pointer actually interacts with it, especially for freshly
        // mapped, undecorated/always-on-top windows. A synthetic click looks like genuine
        // user interaction to the compositor and reliably triggers the focus transfer.
        //
        // Note: this method is typically invoked from the EDT (e.g. via BaseDialog's
        // windowLostFocus handling), and Robot's calls below are synchronous native OS
        // calls. This blocks the EDT for their duration, which can cause brief UI
        // "mini-freezes" (no repaints/event processing) especially on slower hardware
        // such as the Raspberry Pi. This has been accepted deliberately for now, since the
        // blocked duration is very short and only occurs while the focus-forcing feature
        // is enabled; revisit by moving the Robot sequence to a background thread if it
        // turns out to be noticeable in practice.
        //
        // Since the click lands in the middle of the window, it would otherwise be delivered
        // to whatever real component happens to sit there (e.g. a button), triggering an
        // unintended action. To prevent this, a transparent glass pane that swallows mouse
        // events is installed on the window just for the duration of the click, and removed
        // again right afterwards (RootPaneContainer is implemented by both JFrame and JDialog,
        // which covers all current callers of this method).
        RootPaneContainer rootPaneContainer = (window instanceof RootPaneContainer)
                ? (RootPaneContainer) window : null;
        Component previousGlassPane = (rootPaneContainer != null) ? rootPaneContainer.getGlassPane() : null;
        boolean previousGlassPaneVisible = (previousGlassPane != null) && previousGlassPane.isVisible();

        if (rootPaneContainer != null) {
            JPanel clickBlocker = new JPanel();
            clickBlocker.setOpaque(false);
            clickBlocker.addMouseListener(new MouseAdapter() {
                // no action needed - just consuming the event by having a listener registered
                // is enough to stop it from reaching the components underneath
            });
            rootPaneContainer.setGlassPane(clickBlocker);
            clickBlocker.setVisible(true);
        }

        try {
            java.awt.Point location = window.getLocationOnScreen();
            Dimension size = window.getSize();
            java.awt.Robot robot = new java.awt.Robot();
            robot.mouseMove(location.x + size.width / 2, location.y + size.height / 2);
            robot.mousePress(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
            robot.mouseRelease(java.awt.event.InputEvent.BUTTON1_DOWN_MASK);
        } catch (Exception e) {
            // Robot may be unavailable in headless environments or denied by the OS;
            // in that case we simply fall back to the plain toFront()/requestFocus() above.
            Logger.logdebug(e);
        } finally {
            if (rootPaneContainer != null) {
                // Deferred via invokeLater: the synthetic click generates a real, asynchronously
                // delivered MouseEvent. Restoring the original glass pane immediately (synchronously)
                // risks removing the blocker before that event has actually been dispatched.
                SwingUtilities.invokeLater(() -> {
                    rootPaneContainer.setGlassPane(previousGlassPane != null
                            ? previousGlassPane : new JPanel());
                    if (previousGlassPane != null) {
                        previousGlassPane.setVisible(previousGlassPaneVisible);
                    }
                });
            }
        }
    }

	
}