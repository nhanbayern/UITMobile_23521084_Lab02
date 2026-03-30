import pygame
import random
import sys
import neat
import pickle
import os

# Initialize Pygame
pygame.init()

# Constants
SCREEN_WIDTH = 400
SCREEN_HEIGHT = 600
BIRD_WIDTH = 34
BIRD_HEIGHT = 24
PIPE_WIDTH = 52
PIPE_GAP = 150
GRAVITY = 0.5
JUMP_STRENGTH = -8
PIPE_SPEED = 3

# Colors
WHITE = (255, 255, 255)
BLACK = (0, 0, 0)
GREEN = (0, 255, 0)

class Bird:
    def __init__(self, x=50, y=SCREEN_HEIGHT // 2):
        self.x = x
        self.y = y
        self.velocity = 0

    def jump(self):
        self.velocity = JUMP_STRENGTH

    def update(self):
        self.velocity += GRAVITY
        self.y += self.velocity

    def draw(self, screen):
        pygame.draw.rect(screen, BLACK, (self.x, self.y, BIRD_WIDTH, BIRD_HEIGHT))

class Pipe:
    def __init__(self, x):
        self.x = x
        self.height = random.randint(50, SCREEN_HEIGHT - PIPE_GAP - 50)
        self.passed = False

    def update(self):
        self.x -= PIPE_SPEED

    def draw(self, screen):
        # Top pipe
        pygame.draw.rect(screen, GREEN, (self.x, 0, PIPE_WIDTH, self.height))
        # Bottom pipe
        pygame.draw.rect(screen, GREEN, (self.x, self.height + PIPE_GAP, PIPE_WIDTH, SCREEN_HEIGHT - self.height - PIPE_GAP))

    def collide(self, bird):
        # Check collision with top pipe
        if bird.x + BIRD_WIDTH > self.x and bird.x < self.x + PIPE_WIDTH:
            if bird.y < self.height or bird.y + BIRD_HEIGHT > self.height + PIPE_GAP:
                return True
        return False

def test_ai(genome, config):
    # Create neural network
    net = neat.nn.FeedForwardNetwork.create(genome, config)

    # Game setup
    screen = pygame.display.set_mode((SCREEN_WIDTH, SCREEN_HEIGHT))
    pygame.display.set_caption("Flappy Bird AI Test")
    clock = pygame.time.Clock()
    font = pygame.font.Font(None, 24)

    bird = Bird()
    pipes = [Pipe(SCREEN_WIDTH)]
    score = 0

    run = True
    while run:
        clock.tick(60)

        for event in pygame.event.get():
            if event.type == pygame.QUIT:
                run = False

        # Update pipes
        for pipe in pipes:
            pipe.update()

        # Remove off-screen pipes
        pipes = [pipe for pipe in pipes if pipe.x > -PIPE_WIDTH]

        # Add new pipe
        if len(pipes) == 0 or pipes[-1].x < SCREEN_WIDTH - 200:
            pipes.append(Pipe(SCREEN_WIDTH))

        # Get next pipe for AI input
        pipe_ind = 0
        if len(pipes) > 1 and bird.x > pipes[0].x + PIPE_WIDTH:
            pipe_ind = 1

        # AI decision
        output = net.activate((
            bird.y,  # Bird Y position
            abs(bird.y - pipes[pipe_ind].height),  # Distance to top pipe
            abs(bird.y - (pipes[pipe_ind].height + PIPE_GAP))  # Distance to bottom pipe
        ))

        if output[0] > 0.5:  # Jump if output > 0.5
            bird.jump()

        # Update bird
        bird.update()

        # Check collisions
        game_over = False
        for pipe in pipes:
            if pipe.collide(bird):
                game_over = True
                break

        if bird.y + BIRD_HEIGHT > SCREEN_HEIGHT or bird.y < 0:
            game_over = True

        # Update score
        for pipe in pipes:
            if not pipe.passed and pipe.x + PIPE_WIDTH < bird.x:
                pipe.passed = True
                score += 1

        # Draw everything
        screen.fill(WHITE)

        for pipe in pipes:
            pipe.draw(screen)

        bird.draw(screen)

        # Draw score
        score_text = font.render(f"Score: {score}", True, BLACK)
        screen.blit(score_text, (10, 10))

        if game_over:
            game_over_text = font.render("AI Failed! Press R to restart", True, BLACK)
            screen.blit(game_over_text, (SCREEN_WIDTH // 2 - 120, SCREEN_HEIGHT // 2))

        pygame.display.flip()

        # Restart if game over
        if game_over:
            pygame.time.wait(2000)  # Wait 2 seconds
            bird = Bird()
            pipes = [Pipe(SCREEN_WIDTH)]
            score = 0
            for pipe in pipes:
                pipe.passed = False

if __name__ == "__main__":
    local_dir = os.path.dirname(__file__)
    config_path = os.path.join(local_dir, "config.txt")

    config = neat.config.Config(neat.DefaultGenome, neat.DefaultReproduction,
                               neat.DefaultSpeciesSet, neat.DefaultStagnation,
                               config_path)

    # Load winner
    with open("winner.pkl", "rb") as f:
        winner = pickle.load(f)

    test_ai(winner, config)
