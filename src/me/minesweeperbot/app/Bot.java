package me.minesweeperbot.app;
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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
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
	
	/**
	 * X coordinate to the top left of board.
	 */
	private final int xPixels;
	/**
	 * Y coordinate to top left of board.
	 */
	private final int yPixels;
	/**
	 * X distance from top left of board to center of top left cell.
	 */
	private final int firstCellXPixels;
	/**
	 * Y distance from top left of board to center of top left cell.
	 */
	private final int firstCellYPixels;
	/**
	 * Width/height of one cell.
	 */
	private final int cellPixels;
	
	// The color for 8 is the exact same as a mine, so the bot may break if an 8 is encountered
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
	
	private final static int MAX_ITERATIONS = 80;
	
	private final int minesInGame;
	private final boolean flagCells;
	private final boolean startGameClick;
	
	/**
	 * Minesweeper board in (y,x) coordinates
	 */
	private int[][] board;
	private int guessesMade;
	private int minesFound;
	/**
	 * All unopened cells not including mines
	 */
	private int unknownCellsCount;
	private boolean lastMoveWasGuess;
	private Coord lastCellGuessed;
	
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
		
		this.xPixels = x;
		this.yPixels = y;
		flagCells = flagging;
		startGameClick = startGame;
		
		switch (difficulty) {
			case 'B' -> {
				final double WIDTH_SCALE = 1 / 11.25;
				final double HEIGHT_SCALE = 1 / 3.6099;
				final double CELLPIXELS_SCALE = 1 / 10.0;
				board = new int[9][9];
				this.firstCellXPixels = (int) (width * WIDTH_SCALE);
				this.firstCellYPixels = (int) (height * HEIGHT_SCALE);
				this.cellPixels = (int) (width * CELLPIXELS_SCALE);
				minesInGame = 10;
			}
			case 'I' -> {
				final double WIDTH_SCALE = 1 / 18.5;
				final double HEIGHT_SCALE = 1 / 5.73;
				final double CELLPIXELS_SCALE = 1 / 17.0;
				board = new int[16][16];
				this.firstCellXPixels = (int) (width * WIDTH_SCALE);
				this.firstCellYPixels = (int) (height * HEIGHT_SCALE);
				this.cellPixels = (int) (width * CELLPIXELS_SCALE);
				minesInGame = 40;
			}
			case 'E' -> {
				final double WIDTH_SCALE = 1 / 34.4444;
				final double HEIGHT_SCALE = 1 / 5.8156;
				final double CELLPIXELS_SCALE = 1 / 30.5;
				board = new int[16][30];
				this.firstCellXPixels = (int) (width * WIDTH_SCALE);
				this.firstCellYPixels = (int) (height * HEIGHT_SCALE);
				this.cellPixels = (int) (width * CELLPIXELS_SCALE);
				minesInGame = 99;
			}
			default -> {
				throw new IllegalArgumentException("Unexpected value for bot difficulty");
			}
		}
		
		this.guessesMade = 0;
		this.minesFound = 0;
		this.unknownCellsCount = 67; // Temp garbage value, just make sure its not 0
		this.lastMoveWasGuess = false;
		this.lastCellGuessed = null;
		
		for (int[] row : board) Arrays.fill(row, UNOPENED);
		rect = new Rectangle(x, y, width, height);
	}
	
	@Override
	public void run() {
		
		startGame();
		
		// Make sure the bot doesn't run forever
		int iteration = MAX_ITERATIONS;	
		
		while (iteration-- > 0 && isGameRunning) {
			int[] imageData = getScreenCapture(rect);

			checkBoard(imageData);
			
			if (!isGameRunning) break;

			// displayScreenCapture(rect);

			// printBoard();

			Matrix matrix = checkForMines();
			
			solveBoard(matrix);
			
			if (this.unknownCellsCount == 0)
				isGameRunning = false;
		}

		isGameRunning = false;
		System.out.println("Last move was a guess: " + this.lastMoveWasGuess);
		System.out.println("Guesses made: " + this.guessesMade);
		System.out.println("Mines found: " + this.minesFound);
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
	
	@SuppressWarnings("unused")
	private void displayScreenCapture(Rectangle rec) {
		JFrame frame = new JFrame("Screen Capture");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		ImageIcon icon = new ImageIcon(robot.createScreenCapture(rec));
		JLabel label = new JLabel(icon);
		frame.add(label);
		frame.pack();
		frame.setVisible(true);
	}
	
	/**
	 * @return An array of size 4 containing [this.xPixels, this.yPixels, width, height]
	 */
	private int[] findBoard() {
		final int SMILEY_COLOR = -256;
		final int BOARD_EDGE_COLOR = -4342339;
		final int WHITE = -1;
		
		Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
		Rectangle r = new Rectangle(0, 0, (int) screen.getWidth(), (int) screen.getHeight());
		int[] id = getScreenCapture(r);

		int data[] = new int[4];	
		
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
	
	private void startGame() {
		if (!startGameClick) 
			return;
		
		Random r = new Random();
		
		Coord cell = new Coord(r.nextInt(board.length), r.nextInt(board[0].length));
		
		clickCell(cell, 'c');
	}
	
	@FunctionalInterface
	private interface CheckCellValueFromScreenConsumer {
		void getValue(int rgb);
	}
	
	private void checkCellValueFromScreen(Coord cell, int[] imageData, CheckCellValueFromScreenConsumer consumer) {
		int startPixel = (int) (-this.cellPixels * 0.5);
		int endPixel   = (int) (this.cellPixels * 0.25);
		for (int pixel = startPixel; pixel < endPixel; pixel++) {
			if (!isGameRunning) 
				return;
			
			if (!(board[cell.y][cell.x] == UNOPENED || board[cell.y][cell.x] == 0)) 
				return;
			
			int rgb = rect.width * (cell.y * this.cellPixels + pixel + this.firstCellYPixels) + (cell.x * this.cellPixels + pixel + this.firstCellXPixels);
			if (rgb >= imageData.length) 
				return; 
			
			consumer.getValue(imageData[rgb]);
		}
	}
	
	private void checkBoard(int[] imageData) {
		this.unknownCellsCount = 0;
		
		if (this.lastMoveWasGuess) {
			checkCellValueFromScreen(this.lastCellGuessed, imageData, (rgb) -> {
				if (rgb == MINE_CELL_COLOR) {
					System.out.println("Bot made a mistake :(");
					isGameRunning = false;
				}
			});
			
			if (!isGameRunning) 
				return;
		}
		
		// Checks if pop-up asking for name appears when the game finishes
		if (imageData[rect.width - 2] == GAME_END_COLOR || imageData[rect.width / 2] == GAME_END_COLOR) {
			isGameRunning = false;
			System.out.println("Game complete!");
			return;
		}
		
		for (int xScale = this.firstCellXPixels; xScale < this.firstCellXPixels + (this.cellPixels * board[0].length); xScale += this.cellPixels) {
			for (int yScale = this.firstCellYPixels; yScale < this.firstCellYPixels + (this.cellPixels * board.length); yScale += this.cellPixels) {
				
				Coord cell = new Coord((yScale - this.firstCellYPixels) / this.cellPixels, (xScale - this.firstCellXPixels) / this.cellPixels);
				
				if (board[cell.y][cell.x] != UNOPENED) continue;
				
				board[cell.y][cell.x] = 0;	// We set it equal to 0 because there is no rgb difference between the normal background of the board 
											// and a cell with 0. So if we cannot find any rgb related to 1-8 and UNOPENED,
											// the board[y][x] must be 0
				
				checkCellValueFromScreen(cell, imageData, (rgb) -> {
					
					if (rgb == MINE_CELL_COLOR) {
						System.out.println("Bot made a mistake :(");
						isGameRunning = false;
						return;
					}
					
					Integer value = RGBTONUMBER.get(rgb);
					if (value != null) {
						board[cell.y][cell.x] = value.intValue();
					}
				});
				
				if (board[cell.y][cell.x] == UNOPENED)
					this.unknownCellsCount++;
			}
		}
	}
	
	@SuppressWarnings("unused")
	private void printBoard() {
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
	private interface NeighborConsumer {
		void accept(int y, int x);
	}
	
	private void forEachNeighbor(Coord cell, NeighborConsumer consumer) {
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dy == 0 && dx == 0) continue;
				
				int ny = cell.y + dy;
				int nx = cell.x + dx;
				if (ny >= 0 && ny < board.length && nx >= 0 && nx < board[ny].length) { 
					consumer.accept(ny, nx);
				}
			}
		}
	}

	private Matrix checkForMines() {
		
		// We are able to create the matrix here when we check for mines (before solving the board) because 
		// we only use the matrix when there are no more moves (no new marked mines or safe cells). 
		// Therefore, the matrix will be accurate and contain all constraints when we use it.
		Matrix matrix = new Matrix();
		
		for (int i = 0; i < board.length; i++) {		
			for (int j = 0; j < board[i].length; j++) {		
				if (board[i][j] > 0 && board[i][j] < 9) {
					
					ArrayList<Coord> clickableCells = new ArrayList<>();
					ArrayList<Integer> equation = new ArrayList<>();
					int[] minesNear = new int[] {0};
					
					Coord cell = new Coord(i, j);
					
					forEachNeighbor(cell, (ny, nx) -> {
						if (board[ny][nx] == UNOPENED || board[ny][nx] == MINE) {
							clickableCells.add(new Coord(ny, nx));
							
							if (board[ny][nx] == UNOPENED)
								equation.add(ny * board[0].length + nx);
							else
								minesNear[0]++;
						}
					});
					
					if (clickableCells.size() == board[cell.y][cell.x]) {
						
						for (Coord c : clickableCells) {
							if (board[c.y][c.x] == MINE) continue;
							board[c.y][c.x] = MINE;
							this.minesFound++;
							clickCell(c, 'f');
						}
						
					} else {
						
						matrix.insertEquation(equation, board[cell.y][cell.x] - minesNear[0]);
						
					}
				}
			}
		}
		return matrix;
	}
	
	private void solveBoard(Matrix matrix) {
		boolean hasMoreMoves = false;
		
		for (int i = 0; i < board.length; i++) {
			for (int j = 0; j < board[i].length; j++) {
				
				Coord cell = new Coord(i, j);
				
				if (board[cell.y][cell.x] > 0 && board[cell.y][cell.x] < 9) {
				
					int[] minesNear = new int[]{0};
					ArrayList<Coord> doClick = new ArrayList<>();
					
					forEachNeighbor(cell, (ny, nx) -> {
						if (board[ny][nx] == MINE)
							minesNear[0]++;
						else if (board[ny][nx] == UNOPENED)
							doClick.add(new Coord(ny, nx));
					});
					
					int unopenedCellsNear = doClick.size();
					
					if (minesNear[0] == board[cell.y][cell.x] && unopenedCellsNear > 0) {
						
						for (Coord c : doClick) {
							if (board[c.y][c.x] == UNOPENED) {
								
								hasMoreMoves = true;
								this.lastMoveWasGuess = false;
								clickCell(c, 'c');
								
							}
						}
					}
				}
			}
		}
		
		// If there are no more moves and linear programming couldn't find a solution,
		// we calculate all probabilities of mines and make the best guess
		if (!hasMoreMoves && this.unknownCellsCount > 0 && !computeBoardWithMatrix(matrix)) {
			ProbabilityCalculator probCalc = new ProbabilityCalculator(matrix, this.unknownCellsCount, this.minesInGame - this.minesFound);
			Map<Integer, BigDecimal> probabilities = probCalc.calc();
			if (probabilities != null) {
				makeBestGuess(probabilities);
			} else {
				makeRandomGuess();
			}
		}
	}
	
	/**
	 * Solves the board by transforming into a constraint satisfaction problem. 
	 * 
	 * @param matrix A matrix of the edge cells and their constraints.
	 * @return {@code true} if there are moves left; {@code false} otherwise.
	 */
	private boolean computeBoardWithMatrix(Matrix matrix) {
		boolean hasMoreMoves = false;
		double[][] m = matrix.computeRREF();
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
			Coord cell = new Coord(key / board[0].length, key % board[0].length);

			if (mineCells.contains(value) && board[cell.y][cell.x] != MINE) {
				board[cell.y][cell.x] = MINE;
				this.minesFound++;
				clickCell(cell, 'f');
			}
			if (openCells.contains(value)) {
				this.lastMoveWasGuess = false;
				clickCell(cell, 'c');
			}
		});
		
		return hasMoreMoves;
	}
	
	/**
	 * @param cell   The location of the cell.
	 * @param action The action the bot takes; must be either {@code 'c'} to click cell or {@code 'f'} to flag cell.
	 */
	private void clickCell(Coord cell, char action) {
		this.unknownCellsCount--;
		
		if (action == 'f' && !flagCells) 
			return;
		
		int act = (action == 'c' ? InputEvent.BUTTON1_DOWN_MASK : InputEvent.BUTTON3_DOWN_MASK);
		
		int cnt = 5;	// Gives 5 attempts to move the mouse near the desired pixel
		while (cnt >= 0 && !isMouseNear(this.xPixels + this.firstCellXPixels + cell.x * this.cellPixels, this.yPixels + this.firstCellYPixels + cell.y * this.cellPixels, 15)) {
			robot.mouseMove(this.xPixels + this.firstCellXPixels + cell.x * this.cellPixels, this.yPixels + this.firstCellYPixels + cell.y * this.cellPixels);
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
	
	private void makeBestGuess(Map<Integer, BigDecimal> probabilities) {
		Map.Entry<Integer, BigDecimal> lowestProbCell = probabilities.entrySet().stream()
																			.min(Map.Entry.<Integer, BigDecimal>comparingByValue()
																						  .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
																			.orElse(null);
		Coord cell = new Coord(lowestProbCell.getKey() / this.board[0].length, lowestProbCell.getKey() % this.board[0].length);
		BigDecimal probability = lowestProbCell.getValue();	
		
		// If cell is a non-edge cell
		if (lowestProbCell.getKey() == -1) {
			outerLoop:
			for (int i = 0; i < board.length; i++) {
				for (int j = 0; j < board[i].length; j++) {
					boolean[] isEdgeCell = new boolean[] {true};
					
					forEachNeighbor(new Coord(i, j), (ny, nx) -> {
						if (!(board[ny][nx] == UNOPENED || board[ny][nx] == MINE))
							isEdgeCell[0] = false;
					});
					
					if (isEdgeCell[0]) {
						cell = new Coord(i, j);
						break outerLoop;
					}
				}
			}
		}
		
		if (probability.compareTo(BigDecimal.ZERO) > 0) {
			this.guessesMade++;
			this.lastMoveWasGuess = true;
			System.out.printf("Guess at (%d, %d); %.2f%% of being a mine%n", cell.x, cell.y, probability.multiply(new BigDecimal(100)));
		}
		this.lastCellGuessed = cell;
		clickCell(cell, 'c');
	}
	
	private void makeRandomGuess() {
		
		this.guessesMade++;
		this.lastMoveWasGuess = true;
		
		Random r = new Random();
		
		Coord cell = new Coord(r.nextInt(board.length), r.nextInt(board[0].length));
		
		if (this.minesFound < minesInGame - 10) {
			 while (board[cell.y][cell.x] != UNOPENED) {
				cell.x = r.nextInt(board[0].length);
				cell.y = r.nextInt(board.length);
			}
		} else {
			// Find first unopened cell on the board to click so we don't get stuck generating random numbers
			outerLoop:	
			for (int i = 0; i < board.length; i++) {
				for (int j = 0; j < board[i].length; j++) {
					if (board[i][j] == UNOPENED) {
						cell.x = j;
						cell.y = i;
						break outerLoop;
					}
				}
			}
		}
		System.out.println("Guess at (" + cell.x + ", " + cell.y + ")");
		this.lastCellGuessed = cell;
		clickCell(cell, 'c');
	}
	
	/**
	 * @param x 			X coordinate to the top left of board.
	 * @param y				Y coordinate to top left of board.
	 * @param width			Width of the board.
	 * @param height		Height of the board.
	 * @param difficulty	Difficulty of the game; must be either {@code 'B'} for Beginner, {@code 'I'} for Intermediate, {@code 'E'} for Expert.
	 * @param flagging		{@code true} if the bot will flag mines; {@code false} otherwise.
	 * @param startGame		{@code true} if the bot will click a random cell to start the game; {@code false} otherwise.
	 * @param setBoardPos	{@code true} if user manually set board position; {@code false} otherwise.
	 * @return
	 */
	public static Bot getInstance(int x, int y, int width, int height, char difficulty, boolean flagging, boolean startGame, boolean setBoardPos) {
		if (instance == null) {
			instance = new Bot(x, y, width, height, difficulty, flagging, startGame, setBoardPos);
		}
		return instance;
	}
}
