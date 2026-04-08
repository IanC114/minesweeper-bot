import java.awt.AWTException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import java.io.IOException;

// Set board position by clicking on the top left and bottom right edges of the grey outline that make up the entire board
// Select difficulty and press ENTER to start
// JFrame must have window priority for the robot to start

// Article about minesweeper algo: https://massaioli.wordpress.com/2013/01/12/solving-minesweeper-with-matricies/ 
public class MinesweeperBot {
	
	static JFrame mainFrame;
	static JFrame screenFrame;
	
	static int xPixels;
	static int yPixels;
	static int boardWidth;
	static int boardHeight;
	static char difficulty;
	static int settingBoardPos = 0;
	
	static Thread thread;

	public static void main(String[] args) throws AWTException, IOException {
		//openMinesweeper();
		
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
		
		JLabel primedLabel = new JLabel("Minesweeper Bot primed");
		JLabel activeLabel = new JLabel("Minesweeper Bot is active");
		
		JPanel difficultyButtonPanel = new JPanel();
		JButton bDiffButton = new JButton("Beginner");
		JButton iDiffButton = new JButton("Intermediate");
		JButton eDiffButton = new JButton("Expert");
		
		JPanel getBoardPosPanel = new JPanel();
		JButton setBoardPosButton = new JButton("Set Board Position");
		JLabel boardPosLabel = new JLabel("Board Position NOT set");
		CirclePanel mouseClickPos = new CirclePanel();
		
		primedLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
		activeLabel.setFont(new Font("Monospaced", Font.BOLD, 20));
		
		bDiffButton.setBackground(Color.LIGHT_GRAY);
		iDiffButton.setBackground(Color.LIGHT_GRAY);
		eDiffButton.setBackground(Color.LIGHT_GRAY);
		bDiffButton.setEnabled(false);
		iDiffButton.setEnabled(false);
		eDiffButton.setEnabled(false);
		
		setBoardPosButton.setBackground(Color.LIGHT_GRAY);
		
		difficultyButtonPanel.add(bDiffButton);
		difficultyButtonPanel.add(iDiffButton);
		difficultyButtonPanel.add(eDiffButton);
		
		getBoardPosPanel.add(boardPosLabel, BorderLayout.NORTH);
		getBoardPosPanel.add(setBoardPosButton, BorderLayout.SOUTH);
		
		mainFrame.add(primedLabel, BorderLayout.NORTH);
		mainFrame.add(difficultyButtonPanel, BorderLayout.CENTER);
		mainFrame.add(getBoardPosPanel, BorderLayout.SOUTH);
		mainFrame.pack();
		
		mainFrame.setResizable(false);
		mainFrame.setAlwaysOnTop(true);
		mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		
		bDiffButton.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				difficulty = 'B';
				((JButton) e.getSource()).setEnabled(false);
				iDiffButton.setEnabled(true);
				eDiffButton.setEnabled(true);
				boardPosLabel.setText("Hit ENTER to start");
				mainFrame.requestFocus();
		    }
		});
		
		iDiffButton.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				difficulty = 'I';
				((JButton) e.getSource()).setEnabled(false);
				bDiffButton.setEnabled(true);
				eDiffButton.setEnabled(true);
				boardPosLabel.setText("Hit ENTER to start");
				mainFrame.requestFocus();
		    }
		});
		
		eDiffButton.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				difficulty = 'E';
				((JButton) e.getSource()).setEnabled(false);
				bDiffButton.setEnabled(true);
				iDiffButton.setEnabled(true);
				boardPosLabel.setText("Hit ENTER to start");
				mainFrame.requestFocus();
		    }
		});
		
		setBoardPosButton.addActionListener(new ActionListener() {
			@Override
		    public void actionPerformed(ActionEvent e) {
				((JButton) e.getSource()).setEnabled(false);
				settingBoardPos = 1;
				boardPosLabel.setText("Setting board position");
				screenFrame.setVisible(true);
				screenFrame.requestFocus();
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
							boardPosLabel.setText("Invalid Board!");
						} else {
							settingBoardPos = 3;
							bDiffButton.setEnabled(true);
							iDiffButton.setEnabled(true);
							eDiffButton.setEnabled(true);
							boardPosLabel.setText("Board position set");
						}
						screenFrame.setVisible(false);
					}
				}
				
			}
		});
		
		mainFrame.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				
				int keyCode = e.getKeyCode();
				
				if (keyCode == KeyEvent.VK_ENTER && settingBoardPos == 3 && (thread == null || !thread.isAlive())) {
					thread = new Thread(() -> {
						try {
							Bot.getInstance(xPixels, yPixels, boardWidth, boardHeight, difficulty).run();
						} finally {
							javax.swing.SwingUtilities.invokeLater(MinesweeperBot::destroyJFrame);
						}
					});
					thread.start();
					mainFrame.remove(primedLabel);
					mainFrame.remove(difficultyButtonPanel);
					mainFrame.remove(getBoardPosPanel);
					mainFrame.add(activeLabel);
					mainFrame.pack();
				}
			}
		});
		mainFrame.setVisible(true);
	}
	
	static void destroyJFrame() {
		mainFrame.dispose();
		screenFrame.dispose();
	}
	
	static void openMinesweeper() {
		ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start", "C:\\Program Files (x86)\\Internet Explorer\\isexplorer.exe", "https://minesweeperonline.com/");
		try {
			pb.start();
		} catch (IOException e) {
			e.printStackTrace();
		}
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
