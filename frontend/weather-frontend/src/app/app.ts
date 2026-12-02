import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { CampusMap } from './campus-map';


@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, CampusMap],
  templateUrl: './app.html',
  styleUrl: './app.css'
})
export class App {}
