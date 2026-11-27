import { BackLinkComponent } from '../back-link/back-link.component';
import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ChildProgress } from '../../models/pairing.model';
import { PairingService } from '../../services/pairing.service';
import { getErrorMessage } from '../../utils/error.util';
import { accountStatusLabel, gradeLabel, subjectLabel } from '../../utils/label.util';

// Parents: how far each linked student has got. Only counts: no video titles.
@Component({
  selector: 'app-children',
  imports: [BackLinkComponent, DatePipe, RouterLink],
  templateUrl: './children.component.html',
})
export class ChildrenComponent implements OnInit {
  private readonly pairing = inject(PairingService);

  protected readonly gradeLabel = gradeLabel;
  protected readonly subjectLabel = subjectLabel;
  protected readonly accountStatusLabel = accountStatusLabel;

  protected readonly children = signal<ChildProgress[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.pairing.children().subscribe({
      next: (children) => {
        this.children.set(children);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(getErrorMessage(err));
        this.loading.set(false);
      },
    });
  }

  protected percent(child: ChildProgress): number {
    return child.totalVideos === 0 ? 0 : Math.round((100 * child.watchedVideos) / child.totalVideos);
  }
}
