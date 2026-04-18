import java.awt.AWTException;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.io.IOException;

// Set board position by clicking on the top left and bottom right edges of the grey outline that make up the entire board
// Select difficulty and press Start button to start 
public class MinesweeperBot {
	
	static JFrame mainFrame;
	static JFrame screenFrame;
	
	static int xPixels;
	static int yPixels;
	static int boardWidth;
	static int boardHeight;
	static int settingBoardPos = 0;
	static boolean flagging = false;
	static boolean startGameClick = true;
	static boolean difficultySelected = false;
	
	static Thread thread;

	public static void main(String[] args) throws AWTException, IOException {
		javax.swing.SwingUtilities.invokeLater(MinesweeperBot::setUpJFrame);
	}
	
	static void setUpJFrame() {
		
		mainFrame = new JFrame("Minesweeper Bot");
		screenFrame = new JFrame("Screen");
		
		screenFrame.setUndecorated(true);
		screenFrame.setExtendedState(JFrame.MAXIMIZED_BOTH);
		screenFrame.setBackground(new Color(50, 50, 50, 50));
		screenFrame.setVisible(false);
		screenFrame.setLocationRelativeTo(null);
		screenFrame.setLayout(null);
		
		JLabel primedLabel = new JLabel("Minesweeper Bot");
		JLabel activeLabel = new JLabel("Minesweeper Bot is active");
		primedLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
		activeLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
		
		JPanel difficultyPanel = new JPanel();
		JLabel difficultyLabel = new JLabel("Difficulty: ");
		String[] difficultyOptions = {"- Select an Option -", "Beginner", "Intermediate", "Expert"};
		JComboBox<String> difficultyBox = new JComboBox<>();
		difficultyLabel.setFont(new Font("Brittanic Bold", Font.BOLD, 15));
		difficultyPanel.add(difficultyLabel);
		difficultyPanel.add(difficultyBox);
		
		JPanel flagOptionPanel = new JPanel();
		JLabel flagLabel = new JLabel("Flagging: ");
		JButton flagOff = new JButton("Off");
		JButton flagOn = new JButton("On");
		flagLabel.setFont(new Font("Brittanic Bold", Font.PLAIN, 15));
		flagOff.setBackground(Color.LIGHT_GRAY);
		flagOn.setBackground(Color.LIGHT_GRAY);
		flagOff.setEnabled(false);
		flagOptionPanel.add(flagLabel);
		flagOptionPanel.add(flagOff);
		flagOptionPanel.add(flagOn);
		
		JPanel startGameOptionPanel = new JPanel();
		JLabel startLabel = new JLabel("Random first click: ");
		JButton startOff = new JButton("Off");
		JButton startOn = new JButton("On");
		startLabel.setFont(new Font("Brittanic Bold", Font.PLAIN, 15));
		startOff.setBackground(Color.LIGHT_GRAY);
		startOn.setBackground(Color.LIGHT_GRAY);
		startOn.setEnabled(false);
		startGameOptionPanel.add(startLabel);
		startGameOptionPanel.add(startOff);
		startGameOptionPanel.add(startOn);
		
		JButton setBoardPosButton = new JButton("Manually Set Board Position");
		JLabel boardPosLabel = new JLabel("Manually Set Board: false");
		JLabel setBoardInstruct = new JLabel("Click top left and bottom right of board");
		CirclePanel mouseClickPos = new CirclePanel();
		setBoardPosButton.setBackground(Color.LIGHT_GRAY);
		boardPosLabel.setFont(new Font("Brittanic Bold", Font.BOLD, 15));
		
		JButton startButton = new JButton("Start");
		startButton.setBackground(Color.LIGHT_GRAY);
		
		JComponent[] optionComponents = {primedLabel, difficultyPanel, flagOptionPanel, startGameOptionPanel, boardPosLabel, setBoardPosButton, startButton};
		
		JLabel errorMessage = new JLabel();	// Error message if user does not select a difficulty
		
		mainFrame.setLayout(new GridBagLayout());
		GridBagConstraints gbc = new GridBagConstraints();
		gbc.insets = new Insets(5, 1, 1, 1);
		
		gbc.gridx = 0;
		gbc.gridy = 0;
		gbc.fill = GridBagConstraints.CENTER;
		for (JComponent component : optionComponents) {
			mainFrame.add(component, gbc);
			gbc.gridy++;
		}
		
		mainFrame.pack();
		mainFrame.setResizable(false);
		mainFrame.setAlwaysOnTop(true);
		mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		mainFrame.setVisible(true);
		
		difficultyBox.setModel(new DefaultComboBoxModel<String>(difficultyOptions) {
			private static final long serialVersionUID = 1L;
			
			@Override
			public void setSelectedItem(Object o) {
				if (!difficultyOptions[0].equals(o)) {
					super.setSelectedItem(o);
					difficultySelected = true;
				}
			}
		});
		
		setBoardPosButton.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				((JButton) e.getSource()).setEnabled(false);
				settingBoardPos = 1;
				boardPosLabel.setText("Setting board position");
				mainFrame.add(setBoardInstruct, gbc);
				gbc.gridy++;
				mainFrame.pack();
				screenFrame.setVisible(true);
				screenFrame.requestFocus();
		    }
		});
		
		flagOff.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				((JButton) e.getSource()).setEnabled(false);
				flagOn.setEnabled(true);
				flagging = false;
		    }
		});
		
		flagOn.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				((JButton) e.getSource()).setEnabled(false);
				flagOff.setEnabled(true);
				flagging = true;
		    }
		});
		
		startOff.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				((JButton) e.getSource()).setEnabled(false);
				startOn.setEnabled(true);
				startGameClick = false;
		    }
		});
		
		startOn.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				((JButton) e.getSource()).setEnabled(false);
				startOff.setEnabled(true);
				startGameClick = true;
		    }
		});
		
		startButton.addActionListener(new ActionListener() {
			@Override
			public void actionPerformed(ActionEvent e) {
				if (difficultySelected && (thread == null || !thread.isAlive())) {
					char diff = difficultyBox.getSelectedItem().toString().charAt(0);
					boolean setBoardPos = settingBoardPos == 3;
					thread = new Thread(() -> {
						try {
							Bot.getInstance(xPixels, yPixels, boardWidth, boardHeight, diff, flagging, startGameClick, setBoardPos).run();
						} finally {
							javax.swing.SwingUtilities.invokeLater(MinesweeperBot::destroyJFrame);
						}
					});
					thread.start();
					mainFrame.remove(primedLabel);
					mainFrame.remove(difficultyPanel);
					mainFrame.remove(boardPosLabel);
					mainFrame.remove(setBoardPosButton);
					mainFrame.remove(flagOptionPanel);
					mainFrame.remove(startGameOptionPanel);
					mainFrame.remove(startButton);
					mainFrame.remove(errorMessage);
					mainFrame.add(activeLabel);
					mainFrame.pack();
				} else {
					errorMessage.setForeground(Color.RED);
					errorMessage.setFont(new Font("Britannica Bold", Font.BOLD, 20));
					errorMessage.setText("Select a difficulty!");
					mainFrame.add(errorMessage, gbc);
					gbc.gridy++;
					mainFrame.pack();
				}
			}
		});
		
		screenFrame.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (settingBoardPos > 0 && settingBoardPos < 3) {
					int x = e.getXOnScreen();
					int y = e.getYOnScreen();
					if (settingBoardPos == 1) {
						xPixels = x;
						yPixels = y;
						settingBoardPos++;
						mouseClickPos.setBounds(x - 5, y - 5, 10, 10);
						screenFrame.add(mouseClickPos);
						screenFrame.revalidate();
						screenFrame.repaint();
					} else if (settingBoardPos == 2) {
						boardWidth  = x - xPixels;
						boardHeight = y - yPixels;
						setBoardPosButton.setEnabled(true);
						screenFrame.remove(mouseClickPos);
						if (boardWidth <= 0 || boardHeight <= 0) {
							settingBoardPos = 0;
							boardPosLabel.setText("Manually Set Board: false");
						} else {
							settingBoardPos = 3;
							boardPosLabel.setText("Manually Set Board: true");
						}
						mainFrame.remove(setBoardInstruct);
						gbc.gridy--;
						mainFrame.pack();
						screenFrame.setVisible(false);
					}
				}
				
			}
		});
	}
	
	static void destroyJFrame() {
		mainFrame.dispose();
		screenFrame.dispose();
	}
}

@SuppressWarnings("serial")
class CirclePanel extends JPanel {
	CirclePanel() {
		this.setOpaque(false);
	}
	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);
		g.setColor(Color.RED);
		g.fillOval(0, 0, 10, 10);
	}
}
