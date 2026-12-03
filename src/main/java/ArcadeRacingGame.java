import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.transform.Affine;
import javafx.stage.Stage;
import javafx.scene.text.FontWeight;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;



public class ArcadeRacingGame extends Application {
	
	private static final double SCREEN_WIDTH = 1000;
	private static final double SCREEN_HEIGHT = 600;
	
	private final Set<KeyCode> activeKeys = new HashSet<>();
	private final List<Track> tracks = new ArrayList<>();
	private int currentTrackIndex = 0;
	private static Track currentTrack;
	
	private Car player1;
	private Car player2;
	private long raceStartTime = 0;
	private boolean raceStarted = false;
	private String countdownText = "3";
	private boolean raceFinished = false;
	private String winner = "";

@Override
public void start(Stage stage) {
	Canvas canvas = new Canvas(SCREEN_WIDTH, SCREEN_HEIGHT);
	GraphicsContext gc = canvas.getGraphicsContext2D();
	
	//Initialize track catalog
	tracks.add(TrackCatalog.createOvalTrack());
	tracks.add(TrackCatalog.createTechnicalTrack());
	tracks.add(TrackCatalog.createDesertCanyonTrack());
	loadTrack(0);
	
	
	// Initialize palyers with custome car specs
	player1 = new Car(currentTrack.p1Startx, currentTrack.p1StartY, 0, CarSpec.SPEEDSTER);
	player2 = new Car(currentTrack.p2Startx, currentTrack.p2StartY, 0, CarSpec.DRIFT_KING);
	
	StackPane root = new StackPane(canvas);
	Scene scene = new Scene(root, SCREEN_WIDTH, SCREEN_HEIGHT);
	
	// Key listeners
	scene.setOnKeyPressed(e -> {
		activeKeys.add(e.getCode());
		
		
		// switch tracks using T
		if (e.getCode() == KeyCode.T) {
			currentTrackIndex = (currentTrackIndex + 1) % tracks.size();
			loadTrack(currentTrackIndex);
		}
		
		if(e.getCode() == KeyCode.R) {
			loadTrack(currentTrackIndex);
		}
		
	});
	scene.setOnKeyReleased(e -> activeKeys.remove(e.getCode()));
	
	// core game loop
	AnimationTimer gameloop = new AnimationTimer() {
		private long lastNanoTime = 0;
		
		@Override
		public void handle(long currentNanoTime) {
			if (lastNanoTime == 0) {
				lastNanoTime = currentNanoTime;
				return;
			}
			
			// Delta time calculating in seconds (capped at 0.1s)
			double dt = (currentNanoTime - lastNanoTime) / 1_000_000_000.0;
			if (dt > 0.1) dt = 0.1;
			lastNanoTime = currentNanoTime;
			
			updateCountdown(currentNanoTime);
			
			if (raceStarted && !raceFinished) {
				update(dt);
				}
			
			render(gc);
			drawCountdown(gc);
			drawWinner(gc);
		}
	};
	
	
	stage.setTitle("2D  split-screen Arcade racer (press T to switch tracks)");
	stage.setScene(scene);
	stage.setResizable(false);
	stage.show();
	
	
	gameloop.start();
}


private void loadTrack(int index) {
	currentTrack = tracks.get(index);
	raceStartTime = 0;
	raceStarted = false;
	countdownText = "3";
	raceFinished = false;
	winner = "";
	if (player1 != null && player2 != null) {
		player1.reset(currentTrack.p1Startx, currentTrack.p1StartY, 0);
		player2.reset(currentTrack.p2Startx, currentTrack.p2StartY, 0);
		
	}
}

private void updateCountdown(long now) {
	if (raceStartTime == 0) {
		raceStartTime = now;
		
	}
	
	double elapsed = 
			(now - raceStartTime) / 1_000_000_000.0;
	

    if (elapsed < 1) {
        countdownText = "3";
    } else if (elapsed < 2) {
        countdownText = "2";
    } else if (elapsed < 3) {
        countdownText = "1";
    } else if (elapsed < 4) {
        countdownText = "GO!";
        raceStarted = true;
    } else {
        countdownText = "";
        raceStarted = true;
    }
}

private void drawCountdown(GraphicsContext gc) {

    if (countdownText.isEmpty()) {
        return;
    }

    gc.save();

    gc.setFill(Color.rgb(0, 0, 0, 0.4));
    gc.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

    gc.setFont(Font.font("Arial", FontWeight.BOLD, 100));

    if (raceStarted) {
        gc.setFill(Color.LIMEGREEN);
    } else {
        gc.setFill(Color.YELLOW);
    }

    gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);

    gc.fillText(countdownText,
        SCREEN_WIDTH / 4, SCREEN_HEIGHT / 2);

    gc.fillText(countdownText,
        SCREEN_WIDTH * 3 / 4, SCREEN_HEIGHT / 2);

    gc.restore();
} 
private void drawWinner(GraphicsContext gc) {
	if (!raceFinished) {
        return;
    }

    gc.save();

    // Darken the background
    gc.setFill(Color.rgb(0, 0, 0, 0.7));
    gc.fillRect(0, 0, SCREEN_WIDTH, SCREEN_HEIGHT);

    // Display the winner
    gc.setFill(Color.GOLD);
    gc.setFont(Font.font("Arial", FontWeight.BOLD, 48));
    gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);

    gc.fillText(winner,
        SCREEN_WIDTH / 2, SCREEN_HEIGHT / 2);

    // Display completed laps
    gc.setFill(Color.WHITE);
    gc.setFont(Font.font("Arial", FontWeight.BOLD, 24));

    gc.fillText("3 / 3 Laps Completed",
        SCREEN_WIDTH / 2, SCREEN_HEIGHT / 2 + 45);

    // Instructions
    gc.setFont(Font.font("Arial", 18));

    gc.fillText("Press R to Restart | Press T to change tracks",
        SCREEN_WIDTH / 2, SCREEN_HEIGHT / 2 + 85);
    
    

    gc.restore();
}

private void update(double dt) {
	// player 1 controls (WASD)
	boolean p1Throttle = activeKeys.contains(KeyCode.W);
	boolean p1Brake = activeKeys.contains(KeyCode.S);
	boolean p1Left = activeKeys.contains(KeyCode.A);
	boolean p1Right = activeKeys.contains(KeyCode.D);
	double p1Surface = currentTrack.getSurfaceMultiplier(player1.x, player1.y);
	player1.update(dt, p1Throttle, p1Brake, p1Left, p1Right, p1Surface);
	
	// Player 2 controls (Arrow keys)
	boolean p2Throttle = activeKeys.contains(KeyCode.UP);
	boolean p2Brake = activeKeys.contains(KeyCode.DOWN);
	boolean p2Left = activeKeys.contains(KeyCode.LEFT);
	boolean p2Right = activeKeys.contains(KeyCode.RIGHT);
	double p2Surface = currentTrack.getSurfaceMultiplier(player2.x, player2.y);
	player2.update(dt, p2Throttle, p2Brake, p2Left, p2Right, p2Surface);
	checkRaceProgress(player1);
	checkRaceProgress(player2);
	
}
private void checkRaceProgress(Car car) {

    if (car.finished) {
        return;
    }

    // Detect starting and finish line
    boolean onFinishLine =
        car.x >= currentTrack.finishX &&
        car.x <= currentTrack.finishX + 16 &&
        car.y >= currentTrack.finishY &&
        car.y <= currentTrack.finishY
                 + currentTrack.finishHeight;

    // First crossing of the starting line
    if (!car.crossedStart) {
        if (onFinishLine) {
            car.crossedStart = true;
        }
        return;
    }

    // Detect checkpoints in order
    if (car.nextCheckpoint < currentTrack.checkpoints.length) {

        double[] cp =
            currentTrack.checkpoints[car.nextCheckpoint];

        if (car.x >= cp[0] &&
            car.x <= cp[0] + cp[2] &&
            car.y >= cp[1] &&
            car.y <= cp[1] + cp[3]) {

            car.nextCheckpoint++;

            System.out.println(car.spec.name +
                " reached checkpoint " + car.nextCheckpoint);
        }
    }

    // Complete a lap
    if (currentTrack.checkpoints.length > 0 &&
        car.nextCheckpoint == currentTrack.checkpoints.length &&
        onFinishLine) {

        car.laps++;
        car.nextCheckpoint = 0;

        System.out.println(car.spec.name +
            " completed lap " + car.laps);

        // Finish after 3 laps
        if (car.laps >= 3 && !raceFinished) {

            car.finished = true;
            raceFinished = true;

            if (car == player1) {
                winner = "Player 1 Wins!";
            } else {
                winner = "Player 2 Wins!";
            }

            player1.vx = 0;
            player1.vy = 0;

            player2.vx = 0;
            player2.vy = 0;

            System.out.println(winner);
        }
    }
}

private void render(GraphicsContext gc) {
	//clear background
	gc.setFill(Color.rgb(34, 110, 44));
	gc.fillRect(0,  0, SCREEN_WIDTH, SCREEN_HEIGHT);
	
	
	double halfwidth = SCREEN_WIDTH / 2.0;
	
	
	//Viewport 1 (player 1: Left Screen)
	gc.save();
	gc.beginPath();
	gc.rect(0, 0, halfwidth - 2, SCREEN_HEIGHT);
	gc.clip();
	renderViewport(gc, player1, 0, 0, halfwidth, SCREEN_HEIGHT, "p1; WASD");
	gc.restore();
	
	
	// ViewPort2 (Player2: Right Screen)
	gc.save();
	gc.beginPath();
	gc.rect(halfwidth + 2, 0, halfwidth - 2,  SCREEN_HEIGHT);
	gc.clip();
	renderViewport(gc, player2, halfwidth + 2, 0, halfwidth, SCREEN_HEIGHT, "P2: Arrow Keys");
	gc.restore();
	
	// Screen divide bar
	gc.setStroke(Color.WHITE);
	gc.setLineWidth(4);
	gc.strokeLine(halfwidth, 0, halfwidth, SCREEN_HEIGHT);
	
	//Top HUD banner
	gc.setFill(Color.rgb(0, 0, 0, 0.7));
	gc.fillRect(0, 0, SCREEN_WIDTH, 40);
	gc.setFont(Font.font("Arial", FontWeight.BOLD, 15));
	gc.setFill(Color.WHITE);
	gc.fillText("Current Track: " + currentTrack.name + " | Press 'T' to cycle tracks", 20, 25);
	
}



private void renderViewport(GraphicsContext gc, Car target, double vx, double vy, double vw, double vh, String label) {
	double offsetX = target.x - (vw / 2.0);
	double offsetY = target.y - (vh / 2.0);
	
	double worldwidth = currentTrack.grid[0].length *Track.TILE_SIZE;
	double worldheight =currentTrack.grid.length * Track.TILE_SIZE;
	double camerax = target.x - vw / 2.0;
	double cameray = target.y - vh / 2.0;
	
	camerax = Math.max(0,  Math.min(camerax,  worldwidth -vw));
	cameray = Math.max(0,  Math.min(cameray, worldheight -vh));
	
	gc.save();
	gc.translate(vx - camerax, vy - cameray);
	
	// Draw Track
	currentTrack.render(gc);
	
	// Draw cars int the coordinates
	player1.draw(gc);
	player2.draw(gc);
	
	gc.restore();
	
	
	//Hud overlay per viewport
	gc.setFill(Color.WHITE);
	gc.setFont(Font.font("Arial", FontWeight.BOLD, 14));
	gc.fillText(label + " (" + target.spec.name + ")", vx + 15, vy + 65);
	gc.fillText(String.format( "Speed: %.0f", Math.hypot(target.vx, target.vy)), vx +15, vy + 85);
	gc.fillText("Laps: " + target.laps + " / 3" ,
			vx + 15, vy + 105);
	
	gc.fillText("Checkpoints: " + target.nextCheckpoint 
			+ " / " + currentTrack.checkpoints.length,
	vx + 15, vy + 125);
}


public static void main(String[] args) {
	launch(args);
	
}

// Car specification (Stats)
public static class CarSpec {
	public final String name;
	public final double acceleration;
	public final double maxSpeed;
	public final double turnSpeed;
	public final double driftMultiplier;
	public final Color bodyColor;
	
	public CarSpec(String name, double acceleration, double maxSpeed, double turnSpeed, double driftMultiplier, Color bodyColor) {
		this.name = name;
		this.acceleration = acceleration;
		this.maxSpeed = maxSpeed;
		this.turnSpeed = turnSpeed;
		this.driftMultiplier = driftMultiplier;
		this.bodyColor = bodyColor;
		
	}
	
	public static final CarSpec SPEEDSTER = new CarSpec("Speedster", 720, 500, 3.0, 0.84, Color.DODGERBLUE);
	public static final CarSpec DRIFT_KING = new CarSpec("Drift King", 640, 440, 3.8, 0.94, Color.CRIMSON);
	
}

// Car Entity & 2D Vector Physics

public static class Car {
	public double x, y;
	public double vx = 0, vy = 0;
	public double angle = 0; // in radians
	public final CarSpec spec;
	public int laps = 0;
	public int nextCheckpoint = 0;
	public boolean finished = false;
	public boolean crossedStart = false;
	
	public Car (double x, double y, double angle, CarSpec spec) {
		this.x = x;
		this.y = y;
		this.angle = angle;
		this.spec = spec;
		
	}
	
	public void reset(double startX, double startY, double startAngle) {
		this.x = startX;
		this.y = startY;
		this.vx = 0;
		this.vy = 0;
		this.angle = startAngle;
		this.laps = 0;
		this.nextCheckpoint = 0;
		this.finished = false;
		this.crossedStart = false;
	}
	
	
	public void update(double dt, boolean throttle, boolean brake, boolean left,  boolean right, double surfaceMultiplier) {
		// Forward and right vectors
		double fwdx= Math.cos(angle);
		double fwdy = Math.sin(angle);
		double rightx = -Math.sin(angle);
		double righty = Math.cos(angle);
		
		
		// steering dynamics scale with forward movement
		double speed = Math.hypot(vx, vy);
		if (speed > 1.0) {
			double speedFactor = Math.min(1.0, speed / 100.0);
			if (left) angle -= spec.turnSpeed * speedFactor * dt;
			if (right) angle += spec.turnSpeed * speedFactor * dt;
			
		}
		
		
		//Engine drive and braking 
		if (throttle) {
			vx += fwdx * spec.acceleration * surfaceMultiplier * dt;
			vy += fwdy * spec.acceleration * surfaceMultiplier * dt;
			
		}
		
		if (brake) {
			vx -= fwdx * (spec.acceleration * 0.5) * dt;
			vy -= fwdy * (spec.acceleration * 0.5) * dt;
			
		}
		
		// Vector Decomposition
		double dotFwd = (vx *fwdx) + (vy * fwdy);
		double dotRight = (vx * rightx) + (vy * righty);
		
		double vFwdx = fwdx * dotFwd;
		double vFwdy = fwdy * dotFwd;
		double vLatx = rightx * dotRight;
		double vLaty = righty *  dotRight; 
		
		// drift friction
		vx = vFwdx + (vLatx * spec.driftMultiplier);
		vy = vFwdy + (vLaty * spec.driftMultiplier);
		
		// Aerodynamic/ground drag
		vx *= Math.pow(0.985, dt * 60.0);
		vy *= Math.pow(0.985, dt * 60.0);
		
		//Max speed depending on surface
		double maxAllowed = spec.maxSpeed * surfaceMultiplier;
		double mag = Math.hypot(vx, vy);
		if (mag > maxAllowed) {
			vx = (vx / mag) * maxAllowed;
			vy = (vy / mag) * maxAllowed;
		}
		
		// Integrate Position
		if (surfaceMultiplier <= 0.30) {
			vx = -vx * 0.5;
			vy= -vy * 0.5;
		}
		x += vx * dt;
		y += vy * dt; 
		double minx = 20;
		double miny = 20;
		double maxx = (ArcadeRacingGame.currentTrack.grid[0].length * Track.TILE_SIZE) - 20;
		double maxY = (ArcadeRacingGame.currentTrack.grid.length * Track.TILE_SIZE) - 20;
		
		if (x < minx) {
			x = minx;
			vx = -vx * 0.4;
		} else if (x > maxx) {
			x = maxx;
			vx = -vx * 0.4;
		}
		
		if (y < miny) {
			y = miny;
			vy = -vy * 0.4;
		} else if (y >maxY) {
			y = maxY;
			vy =-vy * 0.4;
		}
	}
	

public void draw(GraphicsContext gc) {

    gc.save();
    gc.translate(x, y);
    gc.rotate(Math.toDegrees(angle));

    // 1. Car shadow
    gc.setFill(Color.rgb(0, 0, 0, 0.3));
    gc.fillRoundRect(-18, -9, 39, 21, 6, 6);

    // 2. Four tires
    gc.setFill(Color.BLACK);
    gc.fillRoundRect(-14, -12, 9, 5, 2, 2);
    gc.fillRoundRect(7, -12, 9, 5, 2, 2);
    gc.fillRoundRect(-14, 7, 9, 5, 2, 2);
    gc.fillRoundRect(7, 7, 9, 5, 2, 2);

    // 3. Main car body
    gc.setFill(spec.bodyColor);
    gc.fillRoundRect(-18, -9, 36, 18, 6, 6);

    // 4. Body outline
    gc.setStroke(Color.BLACK);
    gc.setLineWidth(0.8);
    gc.strokeRoundRect(-18, -9, 36, 18, 6, 6);

    // 5. Racing stripe
    gc.setFill(Color.WHITE);
    gc.fillRect(-17, -2, 34, 4);

    // 6. Front windshield
    gc.setFill(Color.LIGHTBLUE);
    gc.fillRoundRect(3, -7, 7, 14, 2, 2);

    // 7. Rear windshield
    gc.setFill(Color.DARKSLATEGRAY);
    gc.fillRoundRect(-12, -7, 5, 14, 2, 2);

    // 8. Headlights
    gc.setFill(Color.LIGHTYELLOW);
    gc.fillRect(14, -7, 3, 4);
    gc.fillRect(14, 3, 3, 4);

    // 9. Rear lights
    gc.setFill(Color.RED);
    gc.fillRect(-18, -7, 3, 4);
    gc.fillRect(-18, 3, 3, 4);

    // 10. Rear spoiler
    gc.setFill(Color.BLACK);
    gc.fillRoundRect(-20, -10, 3, 20, 2, 2);

    gc.restore();
}
}

// Track Management

public static class Track {
	public static final int TILE_SIZE = 64;
	public static final int TILE_GRASS = 0; 
	public static final int TILE_ROAD = 1;
	public static final int TILE_CURB = 2;
	
	public final String name;
	public final int [] [] grid;
	public final double p1Startx, p1StartY;
	public final double p2Startx, p2StartY;
	public double[][] checkpoints;
	public double finishX;
	public double finishY;
	public double finishHeight;
	
	public Track(String name, int [][] grid, double p1StartX, double p1StartY, double p2Startx, double p2StartY) {
		this.name = name;
		this.grid = grid;
		this.p1Startx = p1StartX;
		this.p1StartY = p1StartY;
		this.p2Startx = p2Startx;
		this.p2StartY = p2StartY;
		initializeCheckpoints();
	}
			private void initializeCheckpoints() {

			    finishY = 64;
			    finishHeight = 128;

			    if (name.equals("Oval Speedway")) {

			        finishX = 160;

			        checkpoints = new double[][] {
			            {704, 256, 128, 32},
			            {448, 384, 32, 128},
			            {64, 256, 128, 32}
			        };

			    } else if (name.equals("Technical S-curve")) {

			        finishX = 256;

			        checkpoints = new double[][] {
			            {704, 384, 128, 32},
			            {320, 512, 32, 64},
			            {64, 320, 128, 32}
			        };

			    } else if (name.equals("Desert Canyon")) {

			        finishX = 256;

			        checkpoints = new double[][] {
			            {768, 448, 128, 32},
			            {512, 640, 32, 128},
			            {64, 320, 128, 32}
			        };

			    } else {
			        checkpoints = new double[0][4];
			    }
			}
	
	public double getSurfaceMultiplier(double worldX, double worldY) {
		int tx = (int) (worldX /TILE_SIZE);
		int ty = (int) (worldY / TILE_SIZE);
		
		if (ty < 0 || ty >= grid.length || tx < 0 ||  tx >= grid [0].length) {
			return 0.35;
		}
		
		return switch (grid[ty][tx]) {
		case TILE_ROAD -> 1.0;
		case TILE_CURB -> 0.85;
		default  ->0.45;
		
		};
		
	}
	
	
	public void render(GraphicsContext gc) {

		    gc.save();

		    // Draw track surfaces
		    for (int r = 0; r < grid.length; r++) {
		        for (int c = 0; c < grid[r].length; c++) {

		            int tile = grid[r][c];

		            double x = c * TILE_SIZE;
		            double y = r * TILE_SIZE;

		            if (tile == TILE_ROAD) {

		                // Asphalt
		                gc.setFill(Color.rgb(60, 62, 68));
		                gc.fillRect(x, y, TILE_SIZE, TILE_SIZE);

		            } else if (tile == TILE_CURB) {

		                // Red and white racing curbs
		                for (int i = 0; i < 8; i++) {

		                    if (i % 2 == 0) {
		                        gc.setFill(Color.RED);
		                    } else {
		                        gc.setFill(Color.WHITE);
		                    }

		                    gc.fillRect(
		                        x + i * (TILE_SIZE / 8.0),
		                        y,
		                        TILE_SIZE / 8.0,
		                        TILE_SIZE
		                    );
		                }

		            } else {

		                // Alternating grass colors
		            	if (name.equals("Desert Canyon")) {

		            	    if ((r + c) % 2 == 0) {
		            	        gc.setFill(Color.rgb(218, 185, 125));
		            	    } else {
		            	        gc.setFill(Color.rgb(208, 172, 112));
		            	    }

		            	} else {

		            	    if ((r + c) % 2 == 0) {
		            	        gc.setFill(Color.rgb(34, 110, 44));
		            	    } else {
		            	        gc.setFill(Color.rgb(39, 118, 49));
		            	    }
		            	}
		                gc.fillRect(x, y, TILE_SIZE, TILE_SIZE);
		            }
		        }
		    }

		    // Draw white road boundaries
		    gc.setStroke(Color.WHITE);
		    gc.setLineWidth(2);

		    for (int r = 0; r < grid.length; r++) {
		        for (int c = 0; c < grid[r].length; c++) {

		            if (grid[r][c] == TILE_GRASS) {
		                continue;
		            }

		            double x = c * TILE_SIZE;
		            double y = r * TILE_SIZE;

		            // Top boundary
		            if (r == 0 || grid[r - 1][c] == TILE_GRASS) {
		                gc.strokeLine(x, y, x + TILE_SIZE, y);
		            }

		            // Bottom boundary
		            if (r == grid.length - 1 ||
		                grid[r + 1][c] == TILE_GRASS) {

		                gc.strokeLine(
		                    x, y + TILE_SIZE,
		                    x + TILE_SIZE, y + TILE_SIZE
		                );
		            }

		            // Left boundary
		            if (c == 0 || grid[r][c - 1] == TILE_GRASS) {
		                gc.strokeLine(x, y, x, y + TILE_SIZE);
		            }

		            // Right boundary
		            if (c == grid[r].length - 1 ||
		                grid[r][c + 1] == TILE_GRASS) {

		                gc.strokeLine(
		                    x + TILE_SIZE, y,
		                    x + TILE_SIZE, y + TILE_SIZE
		                );
		            }
		        }
		    }
		 // Checkered start and finish line
		    if (name.equals("Oval Speedway") ||
		    name.equals("Technical S-curve") ||
		    name.equals("Desert Canyon")) {
		    	
		        double finishX = 160;
		        
		        if (name.equals("Technical S-curve")) {
		        	finishX = 256;
		        } else if (name.equals("Desert Canyon")) {
		        	finishX = 192;
		        }
		        	double finishY = 64;
		        double squareSize = 8;

		        for (int r = 0; r < 16; r++) {
		            for (int c = 0; c < 2; c++) {

		                if ((r + c) % 2 == 0) {
		                    gc.setFill(Color.WHITE);
		                } else {
		                    gc.setFill(Color.BLACK);
		                }

		                gc.fillRect(
		                    finishX + c * squareSize,
		                    finishY + r * squareSize,
		                    squareSize,
		                    squareSize
		                );
		            }
		        }
		    }
		    for (int i = 0; i < checkpoints.length; i++) {

		        double[] cp = checkpoints[i];

		        gc.setFill(Color.rgb(255, 215, 0, 0.45));
		        gc.fillRect(cp[0], cp[1], cp[2], cp[3]);

		        gc.setStroke(Color.YELLOW);
		        gc.setLineWidth(2);
		        gc.strokeRect(cp[0], cp[1], cp[2], cp[3]);

		        gc.setFill(Color.WHITE);
		        gc.fillText("CP " + (i + 1),
		            cp[0] + 5, cp[1] + 20);
		    }

		    gc.restore();
		}
	}
	

	// Track Catalog(3 maps)
	public static class TrackCatalog {
		public static Track createOvalTrack() {
			int [][] map = {
					{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
					{0, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 0},
					{0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0},
					{0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0},
					{0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0},
					{0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0},
					{0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0},
					{0, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 0},
					{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
			};
			return new Track("Oval Speedway", map, 96, 85, 96, 107);
		}
		
		public static Track createTechnicalTrack() {
			int [][] map = {
					{0,0,0,0,0,0,0,0,0,0,0,0,0,0},
				    {0,2,1,1,1,1,1,2,0,0,0,0,0,0},
				    {0,1,1,1,1,1,1,1,0,0,0,0,0,0},
				    {0,1,1,0,0,0,1,1,0,0,0,0,0,0},
				    {0,1,1,0,0,0,2,1,1,1,1,1,2,0},
				    {0,1,1,0,0,0,1,1,1,1,1,1,1,0},
				    {0,1,1,0,0,0,0,0,0,0,0,1,1,0},
				    {0,1,1,1,1,1,2,0,0,0,0,1,1,0},
				    {0,2,1,1,1,1,1,1,1,1,1,1,1,0},
				    {0,0,0,0,0,2,1,1,1,1,1,1,2,0},
				    {0,0,0,0,0,0,0,0,0,0,0,0,0,0}
				
			};
			return new Track("Technical S-curve", map, 210, 85, 210, 125);
		}
		
		public static Track createDesertCanyonTrack() {
			int[][] map = {
					  {0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0},
					    {0,2,1,1,1,1,1,2,0,0,0,0,0,0,0,0},
					    {0,1,1,1,1,1,1,1,0,0,0,0,0,0,0,0},
					    {0,1,1,0,0,0,1,1,0,0,0,0,0,0,0,0},
					    {0,1,1,0,0,0,2,1,1,1,1,1,1,2,0,0},
					    {0,1,1,0,0,0,1,1,1,1,1,1,1,1,0,0},
					    {0,1,1,0,0,0,0,0,0,0,0,0,1,1,0,0},
					    {0,1,1,0,0,0,0,0,0,0,0,0,1,1,0,0},
					    {0,1,1,1,1,1,2,0,0,0,0,0,1,1,0,0},
					    {0,2,1,1,1,1,1,0,0,0,0,0,1,1,0,0},
					    {0,0,0,0,0,1,1,1,1,1,1,1,1,1,0,0},
					    {0,0,0,0,0,2,1,1,1,1,1,1,1,2,0,0},
					    {0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0}
				    };
			return new Track ("Desert Canyon", map, 160, 96, 160, 148);
				}
		}
	}
