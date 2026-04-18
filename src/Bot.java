import java.awt.AWTException;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.awt.image.DataBufferInt;
import java.awt.image.WritableRaster;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;

import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;

class Bot implements Runnable {
	
	private static Bot instance;
	
	public static volatile boolean isGameRunning = true;
	
	private Robot robot;
	private Rectangle rect;
	
	private static int xPixels;					// x coordinate to the top left of board
	private static int yPixels;					// y coordinate to top left of board
	private static int firstCellXPixels;		// x distance from top left of board to center of top left cell
	private static int firstCellYPixels;    	// y distance from top left of board to center of top left cell
	private static int cellPixels;				// width/height of one cell
	
	// Note: the color for 8 is the exact same as a mine, so the bot may break if an 8 is encountered
	private final static int UNOPENED_CELL_COLOR = -1;
	private final static int ONE_CELL_COLOR = -16776961;
	private final static int TWO_CELL_COLOR = -16745728;
	private final static int THREE_CELL_COLOR = -65536;
	private final static int FOUR_CELL_COLOR = -16777093;
	private final static int FIVE_CELL_COLOR = -8716288;
	private final static int SIX_CELL_COLOR = -16745605;
	private final static int SEVEN_CELL_COLOR = -16514044;
	private final static int MINE_CELL_COLOR = -16777216;
	private final static int GAME_END_COLOR = -14079703;
	
	private final static int UNOPENED = 9;
	private final static int MINE = -1;
	
	private static final Map<Integer, Integer> RGBTONUMBER = Map.of(
		ONE_CELL_COLOR, 1,
		TWO_CELL_COLOR, 2,
		THREE_CELL_COLOR, 3,
		FOUR_CELL_COLOR, 4,
		FIVE_CELL_COLOR, 5, 
		SIX_CELL_COLOR, 6,
		SEVEN_CELL_COLOR, 7,
		MINE_CELL_COLOR, MINE,
		UNOPENED_CELL_COLOR, UNOPENED
	);
	
	private final int MAX_ITERATIONS = 80;
	
	private int[][] board;						// IMPORTANT NOTE: board is in (y,x) coordinates
	
	private int guessesMade = 0;
	private int minesFound = 0;
	private int unopenedCellsLeft = 67;			// Temp garbage value, just make sure its not 0
	private int minesInGame;
	private boolean lastMoveWasGuess;

	private boolean flagCells;
	private boolean startGameClick;
	
	private int[] lastCellGuessed = new int[2];	// In (y, x) coordinates
	
	private Bot(int x, int y, int width, int height, char difficulty, boolean flagging, boolean startGame, boolean setBoardPos) {
		
		try {
			robot = new Robot();
		} catch (AWTException e) {
			e.printStackTrace();
		}
		
		if (!setBoardPos) {
			int[] data = findBoard();
			x = data[0];
			y = data[1];
			width = data[2];
			height = data[3];
		}
		
		xPixels = x;
		yPixels = y;
		flagCells = flagging;
		startGameClick = startGame;
		
		switch (difficulty) {
			case 'B' -> {
				final double WIDTH_SCALE = 1 / 11.25;
				final double HEIGHT_SCALE = 1 / 3.6099;
				final double CELLPIXELS_SCALE = 1 / 10.0;
				board = new int[9][9];
				firstCellXPixels = (int) (width * WIDTH_SCALE);
				firstCellYPixels = (int) (height * HEIGHT_SCALE);
				cellPixels = (int) (width * CELLPIXELS_SCALE);
				minesInGame = 10;
			}
			case 'I' -> {
				final double WIDTH_SCALE = 1 / 18.5;
				final double HEIGHT_SCALE = 1 / 5.73;
				final double CELLPIXELS_SCALE = 1 / 17.0;
				board = new int[16][16];
				firstCellXPixels = (int) (width * WIDTH_SCALE);
				firstCellYPixels = (int) (height * HEIGHT_SCALE);
				cellPixels = (int) (width * CELLPIXELS_SCALE);
				minesInGame = 40;
			}
			case 'E' -> {
				final double WIDTH_SCALE = 1 / 34.4444;
				final double HEIGHT_SCALE = 1 / 5.8156;
				final double CELLPIXELS_SCALE = 1 / 30.5;
				board = new int[16][30];
				firstCellXPixels = (int) (width * WIDTH_SCALE);
				firstCellYPixels = (int) (height * HEIGHT_SCALE);
				cellPixels = (int) (width * CELLPIXELS_SCALE);
				minesInGame = 99;
			}
		}
		
		for (int[] row : board) Arrays.fill(row, UNOPENED);
		rect = new Rectangle(x, y, width, height);
	}
	
	@Override
	public void run() {
		
		startGame();
		
		int iteration = MAX_ITERATIONS;	// Make sure the bot doesn't run forever
		
		while (iteration-- > 0 && isGameRunning && unopenedCellsLeft > 0) {
			int[] imageData = getScreenCapture(rect);

			checkBoard(imageData);
			
			if (!isGameRunning) break;

			// displayScreenCapture(rect);

			// printBoard();

			Matrix matrix = checkForMines();
			
			solveBoard(matrix);
		}

		isGameRunning = false;
		System.out.println("Guesses made: " + guessesMade);
		System.out.println("Mines found: " + minesFound);
		// System.out.println("Last move was a guess: " + lastMoveWasGuess);
	}
	
	private int[] getScreenCapture(Rectangle rec) {
		BufferedImage image = robot.createScreenCapture(rec);
		if (image.getType() != BufferedImage.TYPE_INT_RGB) {
			BufferedImage rgbImage = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
			Graphics2D g = rgbImage.createGraphics();
			g.drawImage(image, 0, 0, null);
			g.dispose();
			image = rgbImage;
		}
		WritableRaster r = image.getRaster();
		DataBuffer db = r.getDataBuffer();
		DataBufferInt dbi = (DataBufferInt)db;
		return dbi.getData();
	}
	
	// For development use
	void displayScreenCapture(Rectangle rec) {
		JFrame frame = new JFrame("Screen Capture");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		ImageIcon icon = new ImageIcon(robot.createScreenCapture(rec));
		JLabel label = new JLabel(icon);
		frame.add(label);
		frame.pack();
		frame.setVisible(true);
	}
	
	int[] findBoard() {
		final int SMILEY_COLOR = -256;
		final int BOARD_EDGE_COLOR = -4342339;
		final int WHITE = -1;
		
		Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
		Rectangle r = new Rectangle(0, 0, (int) screen.getWidth(), (int) screen.getHeight());
		int[] id = getScreenCapture(r);
		
		int data[] = new int[4];	// data[0] = xPixels, data[1] = yPixels, data[2] = width, data[3] = height
		int index;
		
		for (index = 0; index < id.length; index++) {
			if (id[index] == SMILEY_COLOR) {
				
				while (index > r.width && id[index - r.width] != WHITE) {
					index -= r.width;
				}	// index = Top of smiley button (button to start new game)
				
				while (index > r.width && id[index - r.width] == WHITE) {
					index -= r.width;
				}	// Get past the white part of the smiley button
				
				while (index > 3 * r.width && id[index - 3 * r.width] != WHITE) {
					index -= r.width;
				}	// index = Top of board
				
				while (index - 2 > 0 && id[index - 2] == BOARD_EDGE_COLOR) {
					index -= 2;
				}
				
				data[0] = index % r.width;
				data[1] = index / r.width;
				robot.mouseMove(data[0], data[1]);
				break;
			}
		}	// Find top left of board
		
		for (; index < id.length - 2 * r.width; index += 2 * r.width) {
			if (id[index + 2 * r.width] == WHITE) {
				data[3] = (index / r.width) - data[1];
				break;
			}
		}	// Find bottom left of board
		
		for (; index < id.length - 2; index += 2) {
			if (id[index + 2] == WHITE) {
				data[2] = (index % r.width) - data[0];
				break;
			}
		}	// Find bottom right of board
		
		return data;
	}
	
	void startGame() {
		if (!startGameClick) return;
		
		Random r = new Random();
		
		int x = r.nextInt(board[0].length);
		int y = r.nextInt(board.length);

		clickCell(x, y, 'c');
	}
	
	@FunctionalInterface
	interface CheckCellValueFromScreenConsumer {
		void getValue(int rgb);
	}
	
	private void checkCellValueFromScreen(int y, int x, CheckCellValueFromScreenConsumer consumer) {
		int startPixel = (int) (-cellPixels * 0.5);
		int endPixel   = (int) (cellPixels * 0.25);
		for (int pixel = startPixel; pixel < endPixel; pixel++) {
			if (!isGameRunning) return;
			consumer.getValue(rect.width * (y * cellPixels + pixel + firstCellYPixels) + (x * cellPixels + pixel + firstCellXPixels));
		}
	}
	
	private void checkBoard(int[] imageData) {
		unopenedCellsLeft = 0;
		
		if (lastMoveWasGuess) {
			checkCellValueFromScreen(lastCellGuessed[0], lastCellGuessed[1], (rgb) -> {
				if (imageData[rgb] == MINE_CELL_COLOR) {
					System.out.println("Bot made a mistake :(");
					isGameRunning = false;
				}
			});
			if (!isGameRunning) return;
		}
		
		// Checks if pop-up asking for name appears when the game finishes
		if (imageData[rect.width - 2] == GAME_END_COLOR || imageData[rect.width / 2] == GAME_END_COLOR) {
			isGameRunning = false;
			System.out.println("Game complete!");
			return;
		}
		
		for (int xScale = firstCellXPixels; xScale < firstCellXPixels + (cellPixels * board[0].length); xScale += cellPixels) {
			for (int yScale = firstCellYPixels; yScale < firstCellYPixels + (cellPixels * board.length); yScale += cellPixels) {
				
				int y = (yScale - firstCellYPixels) / cellPixels;
				int x = (xScale - firstCellXPixels) / cellPixels;
				
				if (!(board[y][x] == UNOPENED)) continue;
				
				board[y][x] = 0;	// We set it equal to 0 because there is no rgb difference between the normal background of the board 
									// and a cell with 0. So if we cannot find any rgb related to 1-8 and UNOPENED,
									// the board[y][x] must be 0
				
				checkCellValueFromScreen(y, x, (rgb) -> {
					
					if (imageData[rgb] == MINE_CELL_COLOR) {
						System.out.println("Bot made a mistake :(");
						isGameRunning = false;
						return;
					}
					
					Integer value = RGBTONUMBER.get(imageData[rgb]);
					if (value != null) {
						board[y][x] = value.intValue();
						
						if (board[y][x] == UNOPENED)
							unopenedCellsLeft++;
					}
				});
			}
		}
	}
	
	// For development use
	void printBoard() {
		for (int i = 0; i < board.length; i++) {
			for (int j = 0; j < board[i].length; j++) {
				if (board[i][j] == UNOPENED)
					System.out.print("U");
				else if (board[i][j] == MINE)
					System.out.print("M");
				else
					System.out.print(board[i][j]);
			}
			System.out.println();
		}
	}
	
	@FunctionalInterface
	interface NeighborConsumer {
		void accept(int neighborRow, int neighborCol);
	}
	
	private void forEachNeighbor(int row, int col, NeighborConsumer consumer) {
		for (int dRow = -1; dRow <= 1; dRow++) {
			for (int dCol = -1; dCol <= 1; dCol++) {
				if (dRow == 0 && dCol == 0) continue;
				
				int nr = row + dRow;
				int nc = col + dCol;
				if (nr >= 0 && nr < board.length && nc >= 0 && nc < board[nr].length) { 
					consumer.accept(nr, nc);
				}
			}
		}
	}

	private Matrix checkForMines() {
		
		Matrix matrix = new Matrix();
		
		for (int i = 0; i < board.length; i++) {		
			for (int j = 0; j < board[i].length; j++) {		
				if (board[i][j] > 0 && board[i][j] < 9) {
					
					ArrayList<int[]> clickableCells = new ArrayList<>();
					ArrayList<Integer> equation = new ArrayList<>();
					int[] minesNear = new int[] {0};
					
					int r = i;
					int c = j;
					
					forEachNeighbor(r, c, (nr, nc) -> {
						if (board[nr][nc] == UNOPENED || board[nr][nc] == MINE) {
							clickableCells.add(new int[] {nr, nc});
							
							if (board[nr][nc] == UNOPENED)
								equation.add(nr * board[0].length + nc);
							else
								minesNear[0]++;
						}
					});
					
					if (clickableCells.size() == board[i][j]) {
						
						for (int[] cell : clickableCells) {
							if (board[cell[0]][cell[1]] == MINE) continue;
							board[cell[0]][cell[1]] = MINE;
							unopenedCellsLeft--;
							minesFound++;
							clickCell(cell[1], cell[0], 'f');
						}
						
					} else {
						
						equation.add(board[i][j] - minesNear[0]);
						matrix.insertEquation(equation);
						
					}
				}
			}
		}
		return matrix;
	}
	
	private void solveBoard(Matrix matrix) {
		boolean hasMoreMoves = false;
		double lowestProbabilityOfMine = 1.0;
		int[] lowestProbabilityOfMineCell = new int[2];	
		
		for (int i = 0; i < board.length; i++) {
			for (int j = 0; j < board[i].length; j++) {
				
				if (board[i][j] > 0 && board[i][j] < 9) {
				
					int[] minesNear = new int[]{0};
					ArrayList<int[]> doClick = new ArrayList<>();
					
					int r = i;
					int c = j;
					
					forEachNeighbor(r, c, (nr, nc) -> {
						if (board[nr][nc] == MINE)
							minesNear[0]++;
						else if (board[nr][nc] == UNOPENED)
							doClick.add(new int[] {nr, nc});
					});
					
					int unopenedCellsNear = doClick.size();
					
					if (minesNear[0] == board[i][j] && unopenedCellsNear > 0) {
						
						for (int[] cell : doClick) {
							if (board[cell[0]][cell[1]] == UNOPENED) {
								
								hasMoreMoves = true;
								lastMoveWasGuess = false;
								unopenedCellsLeft--;
								clickCell(cell[1], cell[0], 'c');
								
							}
						}
					} else if (minesNear[0] < board[i][j] && unopenedCellsNear > 0) {
						
						double probability = (board[i][j] - minesNear[0]) / (double) unopenedCellsNear;	// Basic probability: # of mines around cell / # of unopened non-mine cells
						if (lowestProbabilityOfMine > probability) {									// equals probability of mine inside one of the unopened non-mine cells when
							lowestProbabilityOfMine = probability;										// choosing a random unopened non-mine cell to guess
							lowestProbabilityOfMineCell[0] = i;		// y location of cell			
							lowestProbabilityOfMineCell[1] = j;		// x location of cell
						}
						
					}
				}
			}
		}
		
		if (!hasMoreMoves && unopenedCellsLeft > 0 && !computeBoardWithMatrix(matrix)) {	// If there are no more moves and matrix couldn't find a solution
			guessesMade++;
			lastMoveWasGuess = true;
			if (lowestProbabilityOfMine <= (double) (minesInGame - minesFound) / unopenedCellsLeft) {	// Checks if better to guess randomly or make 
				makeGuessNear(lowestProbabilityOfMineCell[1], lowestProbabilityOfMineCell[0]);			// guess from lowest probability of mine cell
			} else {
				makeRandomGuess();
			}
		}
	}
	
	// Returns true if there are moves left, false if there are no moves left
	private boolean computeBoardWithMatrix(Matrix matrix) {
		boolean hasMoreMoves = false;
		matrix.computeRREF();
		double[][] m = matrix.get();
		Map<Integer, Integer> matrixKey = matrix.getKey();
		HashSet<Integer> mineCells = new HashSet<>();
		HashSet<Integer> openCells = new HashSet<>();
		
		
		for (double[] row : m) {
			ArrayList<Integer> positives = new ArrayList<>();
			ArrayList<Integer> negatives = new ArrayList<>();
			
			for (int i = 0; i < row.length - 1; i++) {
				if (row[i] == 1) 
					positives.add(i);
				 else if (row[i] == -1) 
					negatives.add(i);
			}
			
			int totalMines = (int) row[row.length - 1];
			int lowerBound = -negatives.size();
			int upperBound = positives.size();
			
			if (totalMines == 0 && lowerBound == 0 && upperBound > 0) {
				hasMoreMoves = true;
				openCells.addAll(positives);
			} else if (totalMines == upperBound && upperBound > 0) {
				hasMoreMoves = true;
				mineCells.addAll(positives);
				openCells.addAll(negatives);
			} else if (totalMines == lowerBound && lowerBound < 0) {
				hasMoreMoves = true;
				mineCells.addAll(negatives);
				openCells.addAll(positives);
			}
		}
		
		matrixKey.forEach((key, value) -> {
			int row = key / board[0].length;
			int col = key % board[0].length;

			if (mineCells.contains(value) && board[row][col] != MINE) {
				board[row][col] = MINE;
				minesFound++;
				clickCell(col, row, 'f');
			}
			if (openCells.contains(value)) {
				lastMoveWasGuess = false;
				clickCell(col, row, 'c');
			}
		});
		
		return hasMoreMoves;
	}
	
	// Action is either 'c' = click cell or 'f' = flag cell
	private void clickCell(int x, int y, char action) {
		if (action == 'f' && !flagCells) return;
		int act = (action == 'c' ? InputEvent.BUTTON1_DOWN_MASK : InputEvent.BUTTON3_DOWN_MASK);
		
		int cnt = 5;	// Gives 5 attempts to move the mouse near the desired pixel
		while (cnt >= 0 && !isMouseNear(xPixels + firstCellXPixels + x * cellPixels, yPixels + firstCellYPixels + y * cellPixels, 15)) {
			robot.mouseMove(xPixels + firstCellXPixels + x * cellPixels, yPixels + firstCellYPixels + y * cellPixels);
		}
		robot.mousePress(act);
		robot.delay(10);
		robot.mouseRelease(act);
		robot.delay(10);
	}
	
	private boolean isMouseNear(int x, int y, int tolerance) {
		Point ml = MouseInfo.getPointerInfo().getLocation();
		double dx = ml.x - x;
		double dy = ml.y - y;
		double distance = Math.sqrt(dx * dx + dy * dy);
		return distance <= tolerance;
	}
	
	private void makeGuessNear(int x, int y) {		// Chooses first unopened cell it finds near the cell board[y][x] to click
		boolean[] madeGuess = new boolean[] {false};
		forEachNeighbor(y, x, (nr, nc) -> {
			if (madeGuess[0]) return;
			if (board[nr][nc] == UNOPENED) {
				System.out.println("Guess at (" + nc + ", " + nr + ")");
				lastCellGuessed[0] = nr;
				lastCellGuessed[1] = nc;
				clickCell(nc, nr, 'c');
				madeGuess[0] = true;
			}
		});
	}
	
	private void makeRandomGuess() {
		
		Random r = new Random();
		
		int x = r.nextInt(board[0].length);
		int y = r.nextInt(board.length);
		
		if (minesFound < minesInGame - 10) {
			 while (board[y][x] != UNOPENED) {
				x = r.nextInt(board[0].length);
				y = r.nextInt(board.length);
			}
		} else {
			outerLoop:	// Find first unopened cell on the board to click so we don't get stuck generating random numbers
			for (int i = 0; i < board.length; i++) {
				for (int j = 0; j < board[i].length; j++) {
					if (board[i][j] == UNOPENED) {
						x = j;
						y = i;
						break outerLoop;
					}
				}
			}
		}
		System.out.println("Guess at (" + x + ", " + y + ")");
		lastCellGuessed[0] = y;
		lastCellGuessed[1] = x;
		clickCell(x, y, 'c');
	}
	
	public static Bot getInstance(int x, int y, int width, int height, char difficulty, boolean flagging, boolean startGame, boolean setBoardPos) {
		if (instance == null) {
			instance = new Bot(x, y, width, height, difficulty, flagging, startGame, setBoardPos);
		}
		return instance;
	}
}
