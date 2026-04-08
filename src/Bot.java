import java.awt.AWTException;
import java.awt.Dimension;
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
	
	private Rectangle rect;
	
	private static int xPixels;					// x coordinate to the top left of board
	private static int yPixels;					// y coordinate to top left of board
	private static int firstCellXPixels;		// x distance from top left of board to center of top left cell
	private static int firstCellYPixels;    	// y distance from top left of board to center of top left cell
	private static int cellPixels;				// width/height of one cell
	
	private int[][] board;						// IMPORTANT NOTE: board is in (y,x) coordinates
	private int[][] unopenedCellsNear;			// IMPORTANT NOTE: unopenedCellsNear is in (y,x) coordinates
	
	private int guessesMade = 0;
	private int minesFound = 0;
	private int unopenedCellsLeft = 67;			// Temp garbage value, just make sure its not 0
	private int minesInGame;
	
	private boolean lastMoveWasGuess;
	
	private final int UNOPENED_CELL_COLOR = -1;
	private final int ONE_CELL_COLOR = -16776961;
	private final int TWO_CELL_COLOR = -16745728;
	private final int THREE_CELL_COLOR = -65536;
	private final int FOUR_CELL_COLOR = -16777093;
	private final int FIVE_CELL_COLOR = -8716288;
	private final int SIX_CELL_COLOR = -16745605;
	private final int MINE_CELL_COLOR = -16777216;
	private final int GAME_END_COLOR = -14079703;
	
	private final int UNOPENED = 9;
	private final int MINE = -1;
	
	private Bot(int x, int y, int width, int height, char difficulty) {
		/*
		int[] data = findBoard();
		
		System.out.println(data[0] + " " + data[1] + " " + data[2] + " " + data[3]);
		System.out.println(x + " " + y + " " + width + " " + height);*/
		
		xPixels = x;
		yPixels = y;
		
		switch (difficulty) {
		case 'B':
			board = new int[9][9];
			unopenedCellsNear = new int[9][9];
			firstCellXPixels = (int) (width / 11.25);
			firstCellYPixels = (int) (height / 3.6099);
			cellPixels = width / 10;
			minesInGame = 10;
			break;
		case 'I':
			board = new int[16][16];
			unopenedCellsNear = new int[16][16];
			firstCellXPixels = (int) (width / 18.5);
			firstCellYPixels = (int) (height / 5.73);
			cellPixels = width / 17;
			minesInGame = 40;
			break;
		case 'E':
			board = new int[16][30];
			unopenedCellsNear = new int[16][30];
			firstCellXPixels = (int) (width / 34.4444);
			firstCellYPixels = (int) (height / 5.8156);
			cellPixels = width / 31;
			minesInGame = 99;
			break;
		}
		
		for (int[] row : board) Arrays.fill(row, UNOPENED);
		rect = new Rectangle(x, y, width, height);
	}
	
	@Override
	public void run() {
		try {
			Robot robot = new Robot();
			
			startGame(robot);

			int cnt = 200;	//Make sure the bot doesn't run forever
			
			while (cnt-- > 0 && isGameRunning && unopenedCellsLeft != 0) {
				int[] imageData = getScreenCapture(robot, rect);

				checkBoard(imageData);
				
				if (!isGameRunning) break;

				//displayScreenCapture(robot, rect);

				//printBoard();

				Matrix matrix = checkForMines();
				
				solveBoard(robot, imageData, matrix);
				
				//isGameRunning = false;	// REMOVE LATER
			}
		} catch(AWTException e) {
			e.printStackTrace();
		}
		isGameRunning = false;
		System.out.println("Guesses made: " + guessesMade);
		System.out.println("Mines found: " + minesFound);
		System.out.println("Last move was a guess: " + lastMoveWasGuess);
	}
	
	private int[] getScreenCapture(Robot robot, Rectangle rec) {
		BufferedImage image = robot.createScreenCapture(rec);
		WritableRaster r = image.getRaster();
		DataBuffer db = r.getDataBuffer();
		DataBufferInt dbi = (DataBufferInt)db;
		return dbi.getData();
	}

	void displayScreenCapture(Robot robot, Rectangle r) {
		JFrame frame = new JFrame("Screen Capture");
		frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		ImageIcon icon = new ImageIcon(robot.createScreenCapture(r));
		JLabel label = new JLabel(icon);
		frame.add(label);
		frame.pack();
		frame.setVisible(true);
	}
	
	// idk why it doesn't work, dbi is hallucinating. i KNOW x and y positions on dbi are correct
	// but for whatever reason it hallucinates where a pixel's color is the boardedgecolor when
	// finding top left of board
	int[] findBoard() {
		final int BOARDEDGECOLOR = -4342339;
		
		try {
			Robot rob = new Robot();
			Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
			Rectangle r = new Rectangle(0, 0, (int) screen.getWidth(), (int) screen.getHeight());
			int[] id = getScreenCapture(rob, r);
			
			int index = 500 + (120 * r.width);	//TEMP set to 0 later
			int cnt = 0;	// a count to make sure mouse doesn't move forever
			
			while (index < id.length && id[index] != BOARDEDGECOLOR) { //ts doesn't work
				index++;
			}	// Find top left of board
			
			int data[] = new int[4];	// data[0] = xPixels, data[1] = yPixels, data[2] = width, data[3] = height

			System.out.println(index);
			
			data[0] = index % r.width;
			data[1] = index / r.width;
			
			while (index < id.length && id[index + 2 * r.width] == BOARDEDGECOLOR) {
				index += 2 * r.width;
				if (cnt++ < 1000) {
					rob.mouseMove(index % r.width, index / r.width);
					rob.delay(1);
				}
			}	// Find bottom left of board
			
			data[3] = (index / r.width) - data[1] + 5; // +5 to get very edge of board. prob can remove later
			
			cnt = 0;
			
			while (index < id.length && id[index + 2] == BOARDEDGECOLOR) {
				index += 2;
				if (cnt++ < 1000) {
					rob.mouseMove(index % r.width, index / r.width);
					rob.delay(1);
				}
			}	// Find bottom right of board
			
			data[2] = (index % r.width) - data[0] + 5; // +5 to get very edge of board. prob can remove later
			
			return data;
			
		} catch (AWTException e) {
			e.printStackTrace();
		}
		
		return null;
	}
	
	void startGame(Robot robot) {
		Random r = new Random();
		
		int xCoord = r.nextInt(board[0].length) * cellPixels + firstCellXPixels + xPixels;
		int yCoord = r.nextInt(board.length) * cellPixels + firstCellYPixels + yPixels;

		robot.mouseMove(xCoord, yCoord);
		robot.delay(10);
		robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
		robot.delay(10);
		robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
		robot.delay(10);
	}
	
	void checkBoard(int[] imageData) {
		unopenedCellsLeft = 0;
		
		for (int xScale = firstCellXPixels; xScale < firstCellXPixels + (cellPixels * board[0].length); xScale += cellPixels) {
			for (int yScale = firstCellYPixels; yScale < firstCellYPixels + (cellPixels * board.length); yScale += cellPixels) {
				
				//Checks if pop-up asking for name appears when the game finishes
				if (imageData[rect.width - 2] == GAME_END_COLOR) {
					isGameRunning = false;
					System.out.println("Game complete!");
					return;
				}
				
				int y = (yScale - firstCellYPixels) / cellPixels;
				int x = (xScale - firstCellXPixels) / cellPixels;
				
				if (board[y][x] != UNOPENED) continue;
				
				board[y][x] = 0;
				
				int startPixel = (int) (-cellPixels * 0.5);
				int endPixel   = (int) (cellPixels * 0.25);
				
				for (;startPixel < endPixel; startPixel++) {
						
					int rgb = imageData[rect.width * (yScale + startPixel) + (xScale + startPixel)];
					
					switch (rgb) {
					
					case MINE_CELL_COLOR:
						System.out.println("Bot made a mistake :(");
						isGameRunning = false;
						return;
						
					case UNOPENED_CELL_COLOR:
						board[y][x] = UNOPENED;
						unopenedCellsLeft++;
						break;
						
					case ONE_CELL_COLOR:
						board[y][x] = 1;
						break;
						
					case TWO_CELL_COLOR:
						board[y][x] = 2;
						break;
						
					case THREE_CELL_COLOR:
						board[y][x] = 3;
						break;
						
					case FOUR_CELL_COLOR:
						board[y][x] = 4;
						break;
						
					case FIVE_CELL_COLOR:
						board[y][x] = 5;
						break;
						
					case SIX_CELL_COLOR:
						board[y][x] = 6;
						break;
					}
				}
			}
		}
	}
	
	void printBoard() {
		for (int i = 0; i < board.length; i++) {
			for (int j = 0; j < board[i].length; j++) {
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

	Matrix checkForMines() {
		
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
					
					unopenedCellsNear[r][c] = clickableCells.size();
					
					if (unopenedCellsNear[r][c] == board[i][j]) {
						
						for (int[] cell : clickableCells) {
							if (board[cell[0]][cell[1]] == MINE) continue;
							board[cell[0]][cell[1]] = MINE;
							minesFound++;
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
	
	void solveBoard(Robot robot, int[] imageData, Matrix matrix) {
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
						else
							doClick.add(new int[] {nr, nc});
					});
					
					if (minesNear[0] == board[i][j] && unopenedCellsNear[i][j] > 0) {
						
						for (int[] cell : doClick) {
							if (board[cell[0]][cell[1]] == UNOPENED) {
								
								hasMoreMoves = true;
								lastMoveWasGuess = false;
								clickCell(robot, cell[1], cell[0]);
								
							}
						}
					} else if (minesNear[0] < board[i][j] && unopenedCellsNear[i][j] > 0) {
						
						double probability = board[i][j] / (double)unopenedCellsNear[i][j];		//Basic probability: # of mines around cell / # of unopened non-mine cells
						if (lowestProbabilityOfMine >  probability) {							//equals probability of mine inside one of the unopened non-mine cells when
							lowestProbabilityOfMine = probability;								//choosing a random unopened non-mine cell to guess
							lowestProbabilityOfMineCell[0] = i;		//y location of cell			
							lowestProbabilityOfMineCell[1] = j;		//x location of cell
						}
						
					}
				}
			}
		}
		
		if (!hasMoreMoves && !computeBoardWithAlgebra(robot, matrix)) {	//If there are no more moves and algebra couldn't find a solution
			imageData = getScreenCapture(robot, rect);
			checkBoard(imageData);
			checkForMines();
			guessesMade++;
			lastMoveWasGuess = true;
			if (lowestProbabilityOfMine <= (double)(minesInGame - minesFound) / (unopenedCellsLeft - minesInGame + minesFound)) {	//Checks if better to guess randomly or make 
				makeGuessNear(robot, lowestProbabilityOfMineCell[1], lowestProbabilityOfMineCell[0]);									//guess from lowest probability of mine cell
			} else {
				makeRandomGuess(robot);
			}
		}
	}
	
	// We only want to compute the board using algebra when there are no more moves left because 
	// it takes more time to compute the board using algebra than basic solving. We want to avoid
	// this computation as much as possible to reduce time spent solving matrices.
	boolean computeBoardWithAlgebra(Robot robot, Matrix matrix) {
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

			if (mineCells.contains(value)) {
				board[row][col] = MINE;
				minesFound++;
			}
			if (openCells.contains(value)) {
				lastMoveWasGuess = false;
				clickCell(robot, col, row);
			}
		});
		
		return hasMoreMoves;
	}
	
	void clickCell(Robot robot, int x, int y) {
		int cnt = 5;	//Gives 5 attempts to move the mouse near the desired pixel
		while (cnt >= 0 && !isMouseNear(xPixels + firstCellXPixels + x * cellPixels, yPixels + firstCellYPixels + y * cellPixels, 15)) {
			robot.mouseMove(xPixels + firstCellXPixels + x * cellPixels, yPixels + firstCellYPixels + y * cellPixels);
		}
		robot.mousePress(InputEvent.BUTTON1_DOWN_MASK);
		robot.delay(10);
		robot.mouseRelease(InputEvent.BUTTON1_DOWN_MASK);
	}
	
	boolean isMouseNear(int x, int y, int tolerance) {
		Point ml = MouseInfo.getPointerInfo().getLocation();
		double dx = ml.x - x;
		double dy = ml.y - y;
		double distance = Math.sqrt(dx * dx + dy * dy);
		return distance <= tolerance;
	}
	
	void makeGuessNear(Robot robot, int x, int y) {		//Chooses first unopened cell it finds near the cell board[y][x] to click
		forEachNeighbor(y, x, (nr, nc) -> {
			if (board[nr][nc] == UNOPENED) {
				System.out.println("Guess at (" + nc + ", " + nr + ")");
				clickCell(robot, nc, nr);
				return;
			}
		});
	}
	
	void makeRandomGuess(Robot robot) {
		
		Random r = new Random();
		
		int x = r.nextInt(board[0].length);
		int y = r.nextInt(board.length);
		
		if (minesFound < minesInGame - 10) {
			 while (board[y][x] != UNOPENED) {
				x = r.nextInt(board[0].length);
				y = r.nextInt(board.length);
			}
		} else {
			outerLoop:	//Find first unopened cell on the board to click so we don't get stuck generating random numbers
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
		clickCell(robot, x, y);
	}
	
	public static Bot getInstance(int x, int y, int width, int height, char difficulty) {
		if (instance == null) {
			instance = new Bot(x, y, width, height, difficulty);
		}
		return instance;
	}
}
