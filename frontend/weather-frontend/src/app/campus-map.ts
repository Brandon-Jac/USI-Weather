import {
	  AfterViewInit,
	  Component,
	  ElementRef,
	  OnDestroy,
	  PLATFORM_ID,
	  ViewChild,
	  ViewEncapsulation,
	  inject,
	  signal
}  from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import type * as Leaflet from 'leaflet';

// Alert data returned by WeatherAlertController (/api/weather/alerts)
interface WeatherAlert {
	id: string;
	event: string;
	severity: string | null;
	headline: string | null;
	instruction: string | null;
	expires: string | null;
}

type BaseMap = 'street' | 'satellite';

// USI campus (same coordinates the Spring Boot backend uses for the NWS)
const USI_LAT = 37.9625;
const USI_LNG = -87.6775;
const DEFAULT_ZOOM = 13;

@Component({
	selector: 'app-campus-map',
	standalone: true,
	templateUrl: './campus-map.html',
	styleUrl: './campus-map.css',
	// Leaflet creates its own DOM, so these styles must be global
	encapsulation: ViewEncapsulation.None
})
export class CampusMap implements AfterViewInit, OnDestroy {

	private http = inject(HttpClient);
	private platformId = inject(PLATFORM_ID);

	@ViewChild('mapContainer', { static: true })
	private mapContainer!: ElementRef<HTMLDivElement>;

	private L!: typeof Leaflet;
	private map?: Leaflet.Map;
	private baseLayers: Partial<Record<BaseMap, Leaflet.TileLayer>> = {};
	private radarLayer?: Leaflet.TileLayer;
	private radarTimer?: ReturnType<typeof setInterval>;

	// UI state
	baseMap = signal<BaseMap>('street');
	radarOn = signal(true);
	mapReady = signal(false);

	// Alerts
	alerts = signal<WeatherAlert[]>([]);
	alertsError = signal(false);

	private alertsUrl = 'http://localhost:8080/api/weather/alerts';

	async ngAfterViewInit(): Promise<void> {
	  // Leaflet needs the browser (window), so skip server-side rendering
	  if (!isPlatformBrowser(this.platformId)) {
	    return;
	  }

	  const mod = await import('leaflet');
	  this.L = ((mod as any).default ?? mod) as typeof Leaflet;

	  this.createMap();
	  this.loadAlerts();
	}

	ngOnDestroy(): void {
	  if (this.radarTimer) {
	    clearInterval(this.radarTimer);
	  }
	  this.map?.remove();
	}

	// Build the map, layers, and campus marker
	private createMap(): void {
	  const L = this.L;

	  this.map = L.map(this.mapContainer.nativeElement, {
	    center: [USI_LAT, USI_LNG],
	    zoom: DEFAULT_ZOOM,
	    zoomControl: true
	  });

	  this.baseLayers.street = L.tileLayer(
	    'https://tile.openstreetmap.org/{z}/{x}/{y}.png',
	    {
	      maxZoom: 19,
	      attribution:
	        '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
	    }
	  );

	  this.baseLayers.satellite = L.tileLayer(
	    'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',
	    {
	      maxZoom: 19,
	      attribution: 'Imagery &copy; Esri, Maxar, Earthstar Geographics'
	    }
	  );

	  this.baseLayers.street.addTo(this.map);

	  // NEXRAD radar from Iowa State's Mesonet
	  this.radarLayer = L.tileLayer(this.radarUrl(), {
	    opacity: 0.6,
	    maxZoom: 19,
	    attribution:
	      'Radar: <a href="https://mesonet.agron.iastate.edu/">Iowa Environmental Mesonet</a> / NWS'
	  });

	  if (this.radarOn()) {
	    this.radarLayer.addTo(this.map);
	  }

	  // Refresh radar every 5 minutes
	  this.radarTimer = setInterval(() => {
	    this.radarLayer?.setUrl(this.radarUrl());
	  }, 5 * 60 * 1000);

	  // Campus marker (custom icon avoids Leaflet's bundler icon-path problem)
	  const icon = L.divIcon({
	    className: 'campus-map__pin-wrapper',
	    html: '<div class="campus-map__pin"></div>',
	    iconSize: [22, 22],
	    iconAnchor: [11, 11]
	  });

	  L.marker([USI_LAT, USI_LNG], { icon })
	    .addTo(this.map)
	    .bindPopup(
	      '<strong>University of Southern Indiana</strong><br>Evansville, Indiana'
	    );

	  this.mapReady.set(true);
	}

	// Radar URL with a 5-minute cache-busting value
	private radarUrl(): string {
	  const bucket = Math.floor(Date.now() / (5 * 60 * 1000));
	  return (
	    'https://mesonet.agron.iastate.edu/cache/tile.py/1.0.0/' +
	    `nexrad-n0q-900913/{z}/{x}/{y}.png?t=${bucket}`
	  );
	}

	// Switch between street and satellite
	setBaseMap(type: BaseMap): void {
	  if (!this.map || this.baseMap() === type) {
	    return;
	  }

	  const current = this.baseLayers[this.baseMap()];
	  const next = this.baseLayers[type];

	  if (current) this.map.removeLayer(current);
	  if (next) {
	    next.addTo(this.map);
	    next.bringToBack();
	  }

	  this.baseMap.set(type);
	}

	// Show or hide the radar overlay
	toggleRadar(): void {
	  if (!this.map || !this.radarLayer) {
	    return;
	  }

	  if (this.radarOn()) {
	    this.map.removeLayer(this.radarLayer);
	  } else {
	    this.radarLayer.addTo(this.map);
	  }

	  this.radarOn.set(!this.radarOn());
	}

	// Re-center on campus
	recenter(): void {
	  this.map?.setView([USI_LAT, USI_LNG], DEFAULT_ZOOM);
	}

	// Load active alerts from the Spring Boot backend
	loadAlerts(): void {
	  this.alertsError.set(false);

	  this.http.get<WeatherAlert[]>(this.alertsUrl).subscribe({
	    next: data => this.alerts.set(data),
	    error: err => {
	      console.error('Alerts error:', err);
	      this.alerts.set([]);
	      this.alertsError.set(true);
	    }
	  });
	}
}